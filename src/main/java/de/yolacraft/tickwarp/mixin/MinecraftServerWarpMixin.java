package de.yolacraft.tickwarp.mixin;

import de.yolacraft.tickwarp.TickSpeed;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTask;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.TickDurationMonitor;
import net.minecraft.util.Util;
import net.minecraft.util.profiler.Profiler;
import net.minecraft.util.thread.ReentrantThreadExecutor;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerWarpMixin extends ReentrantThreadExecutor<ServerTask> {
    private static final long MSPT = 50L;

    @Shadow private volatile boolean running;
    @Shadow private long timeReference;
    @Shadow @Final private static Logger LOGGER;
    @Shadow private Profiler profiler;
    @Shadow protected abstract void tick(BooleanSupplier shouldKeepTicking);
    @Shadow protected abstract boolean shouldKeepTicking();
    @Shadow private long field_19248;
    @Shadow protected abstract void method_16208();
    @Shadow private volatile boolean loading;
    @Shadow protected abstract void startMonitor(TickDurationMonitor monitor);
    @Shadow private long lastTimeReference;
    @Shadow private boolean waitingForNextTick;
    @Shadow public abstract Iterable<ServerWorld> getWorlds();

    public MinecraftServerWarpMixin(String name)
    {
        super(name);
    }

    @Redirect(method = "runServer", at = @At(value = "FIELD", target = "Lnet/minecraft/server/MinecraftServer;running:Z"))
    private boolean tickwarp$cancelRunLoop(MinecraftServer server)
    {
        return false;
    }

    @Inject(method = "runServer", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/server/MinecraftServer;setFavicon(Lnet/minecraft/server/ServerMetadata;)V"))
    private void tickwarp$modifiedRunLoop(CallbackInfo ci) {
        while (this.running) {
            long msThisTick = MSPT;
            long behind = 0L;
            if (TickSpeed.time_warp_start_time != 0 && TickSpeed.continueWarp()) {
                this.timeReference = this.lastTimeReference = Util.getMeasuringTimeMs();
                msThisTick = 0L;
            } else {
                behind = Util.getMeasuringTimeMs() - this.timeReference;
            }

            if (behind > 2000L && this.timeReference - this.lastTimeReference >= 15000L) {
                long ticksBehind = behind / MSPT;
                LOGGER.warn("Can't keep up! Is the server overloaded? Running {}ms or {} ticks behind", behind, ticksBehind);
                this.timeReference += ticksBehind * MSPT;
                this.lastTimeReference = this.timeReference;
            }

            this.timeReference += msThisTick;
            TickDurationMonitor tickDurationMonitor = TickDurationMonitor.create("Server");
            this.startMonitor(tickDurationMonitor);
            this.profiler.startTick();
            this.profiler.push("tick");
            this.tick(TickSpeed.time_warp_start_time != 0 ? () -> true : this::shouldKeepTicking);
            this.profiler.swap("nextTickWait");
            if (TickSpeed.time_warp_start_time != 0) {
                while (this.tickwarp$runEveryTask()) {
                    Thread.yield();
                }
            }
            this.waitingForNextTick = true;
            this.field_19248 = Math.max(Util.getMeasuringTimeMs() + msThisTick, this.timeReference);
            this.method_16208();
            this.profiler.pop();
            this.profiler.endTick();
            this.loading = true;
        }
    }

    private boolean tickwarp$runEveryTask() {
        if (super.runTask()) {
            return true;
        }
        for (ServerWorld world : getWorlds()) {
            if (world.getChunkManager().executeQueuedTasks()) {
                return true;
            }
        }
        return false;
    }
}
