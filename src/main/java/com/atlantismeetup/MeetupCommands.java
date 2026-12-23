package com.atlantismeetup;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class MeetupCommands {
    private MeetupCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("atlantis")
                        .then(Commands.literal("setup")
                                .executes(context -> setup(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("lobby")
                                .executes(context -> lobby(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("start")
                                .then(Commands.literal("solo")
                                        .executes(context -> solo(context.getSource().getPlayerOrException())))
                                .then(Commands.literal("duo")
                                        .then(Commands.argument("friend", EntityArgument.player())
                                                .executes(context -> duo(
                                                        context.getSource().getPlayerOrException(),
                                                        EntityArgument.getPlayer(context, "friend"))))))
                        .then(Commands.literal("status")
                                .executes(context -> status(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("stop")
                                .executes(context -> stop(context.getSource().getPlayerOrException()))));
    }

    private static int setup(ServerPlayer player) {
        ArenaBuilder.rebuild(player);
        return 1;
    }

    private static int lobby(ServerPlayer player) {
        ArenaBuilder.teleportToLobby(player);
        player.sendSystemMessage(Component.literal("§bAtlantis §7— ты в лобби."));
        return 1;
    }

    private static int solo(ServerPlayer player) {
        MeetupGame.startSolo(player);
        return 1;
    }

    private static int duo(ServerPlayer player, ServerPlayer friend) {
        MeetupGame.startDuo(player, friend);
        return 1;
    }

    private static int status(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("§bAtlantis §7— " + MeetupGame.status(player)));
        return 1;
    }

    private static int stop(ServerPlayer player) {
        MeetupGame.stop(player);
        return 1;
    }
}
