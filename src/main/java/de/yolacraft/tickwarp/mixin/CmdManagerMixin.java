package de.yolacraft.tickwarp.mixin;

import com.mojang.brigadier.CommandDispatcher;
import de.yolacraft.tickwarp.command.TickwarpCmd;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommandManager.class)
public abstract class CmdManagerMixin {
    @Shadow
    @Final
    private CommandDispatcher<ServerCommandSource> dispatcher;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tickwarp$registerCommands(CommandManager.RegistrationEnvironment environment, CallbackInfo ci) {
        TickwarpCmd.register(this.dispatcher);
    }
}
