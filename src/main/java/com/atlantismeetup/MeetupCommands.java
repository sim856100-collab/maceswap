package com.atlantismeetup;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MeetupCommands {
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private MeetupCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("atlantis")
                    .then(Commands.literal("start")
                            .then(Commands.literal("solo")
                                    .executes(context -> startSolo(context.getSource())))
                            .then(Commands.literal("duo")
                                    .then(Commands.argument("friend", EntityArgument.player())
                                            .executes(context -> startDuo(
                                                    context.getSource(),
                                                    EntityArgument.getPlayer(context, "friend"))))))
                    .then(Commands.literal("status")
                            .executes(context -> status(context.getSource())))
                    .then(Commands.literal("stop")
                            .executes(context -> stop(context.getSource()))));
        });
    }

    private static int startSolo(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer host = source.getPlayerOrException();
        clearFor(host.getUUID());
        SESSIONS.put(host.getUUID(), new Session(host.getUUID(), null));
        source.sendSuccess(() -> Component.literal("Atlantis MeetUp: запущен одиночный режим исследователя."), false);
        return 1;
    }

    private static int startDuo(CommandSourceStack source, ServerPlayer friend) throws CommandSyntaxException {
        ServerPlayer host = source.getPlayerOrException();
        if (host.getUUID().equals(friend.getUUID())) {
            source.sendFailure(Component.literal("Для режима duo выбери другого игрока."));
            return 0;
        }
        clearFor(host.getUUID());
        clearFor(friend.getUUID());
        Session session = new Session(host.getUUID(), friend.getUUID());
        SESSIONS.put(host.getUUID(), session);
        SESSIONS.put(friend.getUUID(), session);
        source.sendSuccess(() -> Component.literal("Atlantis MeetUp: совместная сессия duo запущена."), false);
        friend.sendSystemMessage(Component.literal("Ты присоединился к совместной сессии Atlantis MeetUp."));
        return 1;
    }

    private static int status(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Session session = SESSIONS.get(player.getUUID());
        String message = session == null ? "Нет активной сессии Atlantis MeetUp."
                : session.partner() == null ? "Активная сессия: SOLO." : "Активная сессия: DUO.";
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private static int stop(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!SESSIONS.containsKey(player.getUUID())) {
            source.sendSuccess(() -> Component.literal("У тебя нет активной сессии."), false);
            return 0;
        }
        clearFor(player.getUUID());
        source.sendSuccess(() -> Component.literal("Сессия Atlantis MeetUp завершена."), false);
        return 1;
    }

    private static void clearFor(UUID playerId) {
        Session previous = SESSIONS.get(playerId);
        if (previous != null) {
            SESSIONS.remove(previous.host());
            if (previous.partner() != null) {
                SESSIONS.remove(previous.partner());
            }
        }
    }

    private record Session(UUID host, UUID partner) {}
}
