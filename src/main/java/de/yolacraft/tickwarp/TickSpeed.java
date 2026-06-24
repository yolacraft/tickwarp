package de.yolacraft.tickwarp;

// Warp tick logic adapted from Fabric Carpet (MIT, gnembon)

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.BaseText;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;

public class TickSpeed {
    public static long time_bias = 0;
    public static long time_warp_start_time = 0;
    public static long time_warp_scheduled_ticks = 0;
    public static ServerPlayerEntity time_advancerer = null;
    public static String tick_warp_callback = null;
    public static ServerCommandSource tick_warp_sender = null;

    public static BaseText tickrate_advance(ServerPlayerEntity player, int advance, String callback, ServerCommandSource source) {
        if (0 == advance) {
            tick_warp_callback = null;
            if (source != tick_warp_sender) {
                tick_warp_sender = null;
            }
            if (time_bias > 0) {
                finish_time_warp();
                tick_warp_sender = null;
                return message("Warp interrupted", Formatting.GREEN, Formatting.ITALIC);
            }
            return message("No warp in progress", Formatting.RED, Formatting.ITALIC);
        }
        if (time_bias > 0) {
            String who = "Another player";
            if (time_advancerer != null) {
                who = time_advancerer.getEntityName();
            }
            return message(who + " is already advancing time at the moment. Try later or ask them", Formatting.GREEN);
        }
        time_advancerer = player;
        time_warp_start_time = System.nanoTime();
        time_warp_scheduled_ticks = advance;
        time_bias = advance;
        tick_warp_callback = callback;
        tick_warp_sender = source;
        return message("warping...", Formatting.GRAY);
    }

    public static void finish_time_warp() {
        long completed_ticks = time_warp_scheduled_ticks - time_bias;
        double milis_to_complete = System.nanoTime() - time_warp_start_time;
        if (milis_to_complete == 0.0) {
            milis_to_complete = 1.0;
        }
        milis_to_complete /= 1000000.0;
        int tps = (int) (1000.0D * completed_ticks / milis_to_complete);
        time_warp_scheduled_ticks = 0;
        time_warp_start_time = 0;
        MinecraftServer server = tick_warp_sender != null ? tick_warp_sender.getMinecraftServer() : null;
        if (tick_warp_callback != null && tick_warp_sender != null) {
            CommandManager commandManager = tick_warp_sender.getMinecraftServer().getCommandManager();
            try {
                commandManager.execute(tick_warp_sender, tick_warp_callback);
            }
            catch (Throwable ignored) {
                if (time_advancerer != null) {
                    time_advancerer.sendSystemMessage(
                            message("Command Callback failed - unknown error: /" + tick_warp_callback, Formatting.RED),
                            Util.NIL_UUID
                    );
                }
            }
            tick_warp_callback = null;
            tick_warp_sender = null;
        }
        String completion = String.format("%.1fs @ %dtps", milis_to_complete / 1000.0, tps);
        BaseText completionMessage = message(completion, Formatting.GRAY);
        if (time_advancerer != null) {
            time_advancerer.sendSystemMessage(completionMessage, Util.NIL_UUID);
            time_advancerer = null;
        } else if (server != null) {
            server.sendSystemMessage(completionMessage, Util.NIL_UUID);
        }
        time_bias = 0;
    }

    public static boolean continueWarp() {
        if (time_bias > 0) {
            if (time_bias == time_warp_scheduled_ticks) {
                time_warp_start_time = System.nanoTime();
            }
            time_bias -= 1;
            return true;
        } else {
            finish_time_warp();
            return false;
        }
    }

    private static BaseText message(String text, Formatting... formatting) {
        BaseText message = new LiteralText(text);
        Style style = Style.EMPTY;
        for (Formatting entry : formatting) {
            style = style.withFormatting(entry);
        }
        message.setStyle(style);
        return message;
    }
}
