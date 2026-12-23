package com.atlantismeetup;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MeetupGame {
    private static final Map<UUID, Match> BY_PLAYER = new HashMap<>();

    private MeetupGame() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(MeetupGame::tick);
    }

    public static void startSolo(ServerPlayer player) {
        stopIfPlaying(player);
        Match match = new Match((ServerLevel) player.level(), player.getUUID(), null);
        BY_PLAYER.put(player.getUUID(), match);
        ArenaBuilder.teleportToSide(player, true);
        giveGadgets(player);
        player.sendSystemMessage(Component.literal(
                "§bATLANTIS SOLO §7— захвати центральный кристалл. Набери 25 очков за 3 минуты!"));
    }

    public static void startDuo(ServerPlayer first, ServerPlayer second) {
        if (first.getUUID().equals(second.getUUID())) {
            first.sendSystemMessage(Component.literal("§cДля DUO нужен второй игрок."));
            return;
        }
        if (first.level() != second.level()) {
            first.sendSystemMessage(Component.literal("§cВы с другом должны находиться в одном мире."));
            return;
        }

        stopIfPlaying(first);
        stopIfPlaying(second);
        Match match = new Match((ServerLevel) first.level(), first.getUUID(), second.getUUID());
        BY_PLAYER.put(first.getUUID(), match);
        BY_PLAYER.put(second.getUUID(), match);
        ArenaBuilder.teleportToSide(first, true);
        ArenaBuilder.teleportToSide(second, false);
        giveGadgets(first);
        giveGadgets(second);

        Component message = Component.literal(
                "§bATLANTIS DUO §7— удерживайте центральный кристалл. Первым набрать 25 очков!");
        first.sendSystemMessage(message);
        second.sendSystemMessage(message);
    }

    public static void stop(ServerPlayer player) {
        Match match = BY_PLAYER.get(player.getUUID());
        if (match == null) {
            player.sendSystemMessage(Component.literal("§7У тебя нет активного матча."));
            return;
        }
        finish(match, "Матч остановлен.");
    }

    public static String status(ServerPlayer player) {
        Match m = BY_PLAYER.get(player.getUUID());
        if (m == null) return "Нет активного матча. Используй /atlantis start solo или duo.";
        return "Счёт: " + m.firstScore + " : " + m.secondScore
                + " | осталось " + Math.max(0, m.timeLeft / 20) + " сек.";
    }

    public static void activateCrystal(ServerPlayer player, boolean strong) {
        Match match = BY_PLAYER.get(player.getUUID());
        if (match == null) {
            player.displayClientMessage(Component.literal("§7Сначала начни матч: /atlantis start solo"), true);
            return;
        }
        if (!insideCaptureZone(player, match.center)) {
            player.displayClientMessage(Component.literal("§bПодойди к центральному кристаллу, чтобы настроить линзу."), true);
            return;
        }

        int bonus = strong ? 5 : 2;
        if (match.first.equals(player.getUUID())) match.firstScore += bonus;
        else if (player.getUUID().equals(match.second)) match.secondScore += bonus;

        player.displayClientMessage(Component.literal("§d✦ Кристалл добавил +" + bonus + " очков!"), true);
        announce(match, "Кристалл настроен: +" + bonus + " очков.");
    }

    private static void tick(MinecraftServer server) {
        Set<Match> uniqueMatches = new HashSet<>(BY_PLAYER.values());
        for (Match match : uniqueMatches) {
            if (match.finished) continue;

            ServerPlayer first = server.getPlayerList().getPlayer(match.first);
            ServerPlayer second = match.second == null ? null : server.getPlayerList().getPlayer(match.second);
            if (first == null || (match.second != null && second == null)) {
                finish(match, "Матч завершён: игрок вышел.");
                continue;
            }

            recoverIfFallen(first, match, true);
            if (second != null) recoverIfFallen(second, match, false);

            match.timeLeft--;
            if (match.timeLeft % 20 == 0) {
                boolean firstOnPoint = insideCaptureZone(first, match.center);
                boolean secondOnPoint = second != null && insideCaptureZone(second, match.center);

                if (firstOnPoint && !secondOnPoint) match.firstScore++;
                if (secondOnPoint && !firstOnPoint) match.secondScore++;

                String left = match.second == null
                        ? "ТВОЙ СЧЁТ " + match.firstScore + "/25"
                        : name(first) + " " + match.firstScore + " : " + match.secondScore + " " + name(second);
                String right = match.second == null
                        ? "Центр: " + (firstOnPoint ? "ЗАХВАЧЕН" : "иди к кристаллу")
                        : firstOnPoint && secondOnPoint ? "КРИСТАЛЛ ОСПАРИВАЕТСЯ"
                        : firstOnPoint ? name(first) + " удерживает центр"
                        : secondOnPoint ? name(second) + " удерживает центр" : "центр свободен";

                sendActionbar(first, match, left + " | " + right);
                if (second != null) sendActionbar(second, match, left + " | " + right);

                if (match.firstScore >= 25 || match.secondScore >= 25 || match.timeLeft <= 0) {
                    finish(match, null);
                }
            }
        }
    }

    private static void sendActionbar(ServerPlayer player, Match match, String details) {
        int seconds = Math.max(0, match.timeLeft / 20);
        String time = String.format("%02d:%02d", seconds / 60, seconds % 60);
        player.displayClientMessage(Component.literal("§bATLANTIS §f" + time + " §7| " + details), true);
    }

    private static boolean insideCaptureZone(ServerPlayer player, BlockPos center) {
        double dx = player.getX() - (center.getX() + 0.5);
        double dz = player.getZ() - (center.getZ() + 0.5);
        double dy = player.getY() - (center.getY() + 2.0);
        return dx * dx + dz * dz <= 25.0 && Math.abs(dy) <= 5.0;
    }

    private static void recoverIfFallen(ServerPlayer player, Match match, boolean first) {
        if (player.getY() < match.center.getY() - 8) {
            ArenaBuilder.teleportToSide(player, first);
            player.sendSystemMessage(Component.literal("§bАтлантида §7— возвращение на стартовую площадку."));
        }
    }

    private static void giveGadgets(ServerPlayer player) {
        player.getInventory().add(new ItemStack(AtlantisMeetUp.WIND_ORB));
        player.getInventory().add(new ItemStack(AtlantisMeetUp.FROST_SIGIL));
        player.getInventory().add(new ItemStack(AtlantisMeetUp.STORM_COMPASS));
        player.getInventory().add(new ItemStack(AtlantisMeetUp.SHADOW_PENDANT));
        player.getInventory().add(new ItemStack(AtlantisMeetUp.EMBER_LANTERN));
        player.getInventory().add(new ItemStack(AtlantisMeetUp.CRYSTAL_LENS));
    }

    private static void stopIfPlaying(ServerPlayer player) {
        Match previous = BY_PLAYER.get(player.getUUID());
        if (previous != null) finish(previous, "Предыдущий матч завершён.");
    }

    private static void finish(Match match, String customMessage) {
        if (match.finished) return;
        match.finished = true;
        ServerPlayer first = match.level.getServer().getPlayerList().getPlayer(match.first);
        ServerPlayer second = match.second == null ? null : match.level.getServer().getPlayerList().getPlayer(match.second);

        String result;
        if (customMessage != null) {
            result = customMessage;
        } else if (match.second == null) {
            result = "Тренировка окончена! Твой счёт: " + match.firstScore + ".";
        } else if (match.firstScore > match.secondScore) {
            result = "Победитель: " + (first == null ? "Игрок 1" : name(first)) + "!";
        } else if (match.secondScore > match.firstScore) {
            result = "Победитель: " + (second == null ? "Игрок 2" : name(second)) + "!";
        } else {
            result = "Ничья! Кристалл никто не удержал.";
        }

        Component message = Component.literal("§bATLANTIS §f" + result);
        if (first != null) {
            first.sendSystemMessage(message);
            ArenaBuilder.teleportToLobby(first);
        }
        if (second != null) {
            second.sendSystemMessage(message);
            ArenaBuilder.teleportToLobby(second);
        }
        BY_PLAYER.remove(match.first);
        if (match.second != null) BY_PLAYER.remove(match.second);
    }

    private static void announce(Match match, String message) {
        ServerPlayer first = match.level.getServer().getPlayerList().getPlayer(match.first);
        ServerPlayer second = match.second == null ? null : match.level.getServer().getPlayerList().getPlayer(match.second);
        if (first != null) first.sendSystemMessage(Component.literal("§d" + message));
        if (second != null) second.sendSystemMessage(Component.literal("§d" + message));
    }

    private static String name(ServerPlayer player) {
        return player.getName().getString();
    }

    private static final class Match {
        private final ServerLevel level;
        private final UUID first;
        private final UUID second;
        private final BlockPos center;
        private int timeLeft = 20 * 180;
        private int firstScore;
        private int secondScore;
        private boolean finished;

        private Match(ServerLevel level, UUID first, UUID second) {
            this.level = level;
            this.first = first;
            this.second = second;
            this.center = ArenaBuilder.getCenter(level);
        }
    }
}
