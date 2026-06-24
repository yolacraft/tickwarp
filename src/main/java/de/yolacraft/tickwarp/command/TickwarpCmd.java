package de.yolacraft.tickwarp.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.yolacraft.tickwarp.TickSpeed;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.BaseText;

import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;
import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class TickwarpCmd {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> tick = literal("tick")
                .requires(source -> source.hasPermissionLevel(2))
                .then(literal("warp")
                .executes(c -> setWarp(c.getSource(), 0, null))
                .then(argument("ticks", integer(0))
                .executes(c -> setWarp(c.getSource(), getInteger(c, "ticks"), null))
                .then(argument("tail command", greedyString())
                 .executes(c -> setWarp(
                         c.getSource(),
                         getInteger(c, "ticks"),
                         getString(c, "tail command"))))));
        dispatcher.register(tick);

        dispatcher.register(
                literal("carpet")
                        .executes(ctx -> {
                            ctx.getSource().sendFeedback(
                                    new net.minecraft.text.LiteralText(
                                            "This is NOT carpet mod. This command is here to make the mod work on the Bastion Practice Map."
                                    ),
                                    false
                            );
                            return 1;
                        })
        );
    }

    private static int setWarp(ServerCommandSource source, int advance, String tailCommand) {
        ServerPlayerEntity p = null;
        try {
            p = source.getPlayer();
        }
        catch (CommandSyntaxException ignored) {

        }
        BaseText message = TickSpeed.tickrate_advance(p, advance, tailCommand, source);
        source.sendFeedback(message, false);
        return 1;
    }
}