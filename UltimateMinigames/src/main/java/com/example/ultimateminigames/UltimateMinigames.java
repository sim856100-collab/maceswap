package com.example.ultimateminigames;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod(UltimateMinigames.MOD_ID)
public class UltimateMinigames {
    public static final String MOD_ID = "ultimateminigames";

    private static final String[][] MODES = {
        {"pvp", "⚔ PvP Arena"}, {"sniper", "🎯 Sniper"}, {"parkour", "🏃 Parkour"},
        {"buildbattle", "🧱 Build Battle"}, {"tntrun", "💥 TNT Run"},
        {"knockback", "🥊 Knockback"}, {"quiz", "🧠 Quiz"},
        {"bridge", "🌉 Bridge Builder"}, {"treasure", "💎 Treasure Hunt"},
        {"maze", "🌀 Maze"}
    };

    private final Map<String, LinkedHashSet<UUID>> queues = new HashMap<>();
    private final Map<UUID, String> activeMatches = new HashMap<>();
    private final Map<String, Match> matches = new HashMap<>();

    public UltimateMinigames() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getServer().execute(() -> showMenu(player));
        }
    }

    @SubscribeEvent
    public void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            leaveEverywhere(player, true);
        }
    }

    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            String matchId = activeMatches.get(player.getUUID());
            if (matchId != null) finishPlayer(player, matchId, true);
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("minigames")
            .executes(ctx -> { showMenu(ctx.getSource().getPlayerOrException()); return 1; })
            .then(Commands.literal("join")
                .then(Commands.argument("mode", StringArgumentType.word())
                    .suggests((ctx, builder) -> {
                        for (String[] mode : MODES) builder.suggest(mode[0]);
                        return builder.buildFuture();
                    })
                    .executes(ctx -> joinQueue(ctx.getSource().getPlayerOrException(),
                        StringArgumentType.getString(ctx, "mode")))))
            .then(Commands.literal("leave")
                .executes(ctx -> { leaveEverywhere(ctx.getSource().getPlayerOrException(), false); return 1; }))
            .then(Commands.literal("start")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("mode", StringArgumentType.word())
                    .suggests((ctx, builder) -> {
                        for (String[] mode : MODES) builder.suggest(mode[0]);
                        return builder.buildFuture();
                    })
                    .executes(ctx -> forceStart(ctx.getSource().getServer(),
                        StringArgumentType.getString(ctx, "mode"))))));
    }

    private void showMenu(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_AQUA));
        player.sendSystemMessage(Component.literal("      ULTIMATE MINIGAMES").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("Выбери режим. Игра начнётся, когда присоединится второй игрок:")
            .withStyle(ChatFormatting.YELLOW));
        for (String[] mode : MODES) {
            Component option = Component.literal("  ▶ " + mode[1])
                .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/minigames join " + mode[0])));
            player.sendSystemMessage(option);
        }
        player.sendSystemMessage(Component.literal("/minigames leave — выйти из очереди или матча")
            .withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_AQUA));
    }

    private int joinQueue(ServerPlayer player, String rawMode) {
        String mode = rawMode.toLowerCase(Locale.ROOT);
        if (!isMode(mode)) {
            player.sendSystemMessage(Component.literal("Неизвестный режим. Напиши /minigames").withStyle(ChatFormatting.RED));
            return 0;
        }
        if (activeMatches.containsKey(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Ты уже участвуешь в матче. Напиши /minigames leave.")
                .withStyle(ChatFormatting.RED));
            return 0;
        }
        leaveQueues(player.getUUID());
        LinkedHashSet<UUID> queue = queues.computeIfAbsent(mode, key -> new LinkedHashSet<>());
        queue.add(player.getUUID());
        broadcastQueue(player.getServer(), mode, queue.size());
        if (queue.size() >= 2) startMatch(player.getServer(), mode);
        return 1;
    }

    private int forceStart(MinecraftServer server, String mode) {
        mode = mode.toLowerCase(Locale.ROOT);
        if (!isMode(mode)) return 0;
        LinkedHashSet<UUID> queue = queues.get(mode);
        if (queue == null || queue.size() < 2) return 0;
        startMatch(server, mode);
        return 1;
    }

    private void startMatch(MinecraftServer server, String mode) {
        LinkedHashSet<UUID> queue = queues.get(mode);
        if (queue == null || queue.size() < 2 || matches.containsKey(mode)) return;

        List<ServerPlayer> players = new ArrayList<>();
        Iterator<UUID> iterator = queue.iterator();
        while (iterator.hasNext()) {
            UUID id = iterator.next();
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) iterator.remove();
            else players.add(p);
        }
        if (players.size() < 2) return;

        ServerPlayer host = players.get(0);
        ServerLevel level = host.serverLevel();
        int x = host.blockPosition().getX() + 40;
        int z = host.blockPosition().getZ();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        BlockPos center = new BlockPos(x, y, z);
        buildArena(level, center, mode);

        Match match = new Match(mode, level, center);
        matches.put(mode, match);
        queue.clear();

        for (int i = 0; i < players.size(); i++) {
            ServerPlayer p = players.get(i);
            match.players.add(p.getUUID());
            activeMatches.put(p.getUUID(), mode);
            p.getInventory().clearContent();
            p.removeAllEffects();
            giveKit(p, mode);
            double offset = i == 0 ? -5.5 : 5.5;
            p.teleportTo(level, x + offset, y + 1.0, z + 0.5, p.getYRot(), p.getXRot());
            p.sendSystemMessage(Component.literal("Матч " + mode + " начался! Игроков: " + players.size())
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        announce(level, "ULTIMATE MINIGAMES: матч начался — " + mode + "!");
    }

    private void finishPlayer(ServerPlayer player, String mode, boolean eliminated) {
        Match match = matches.get(mode);
        if (match == null || !match.players.remove(player.getUUID())) return;
        activeMatches.remove(player.getUUID());
        if (eliminated) player.sendSystemMessage(Component.literal("Ты выбыл из матча " + mode + ".")
            .withStyle(ChatFormatting.RED));

        List<UUID> remaining = new ArrayList<>(match.players);
        if (remaining.size() <= 1) {
            ServerPlayer winner = remaining.isEmpty() ? null : player.getServer().getPlayerList().getPlayer(remaining.get(0));
            String result = winner == null ? "Матч завершён без победителя." : "Победитель: " + winner.getGameProfile().getName() + "!";
            announce(match.level, result);
            if (winner != null) winner.sendSystemMessage(Component.literal("🏆 Ты победил!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            for (UUID id : remaining) activeMatches.remove(id);
            matches.remove(mode);
        }
    }

    private void leaveEverywhere(ServerPlayer player, boolean disconnect) {
        UUID id = player.getUUID();
        leaveQueues(id);
        String mode = activeMatches.get(id);
        if (mode != null) finishPlayer(player, mode, false);
        if (!disconnect && player.connection != null)
            player.sendSystemMessage(Component.literal("Ты вышел из очереди/матча.").withStyle(ChatFormatting.YELLOW));
    }

    private void leaveQueues(UUID id) {
        for (LinkedHashSet<UUID> queue : queues.values()) queue.remove(id);
    }

    private void broadcastQueue(MinecraftServer server, String mode, int size) {
        String msg = "Очередь " + mode + ": " + size + " игрок(ов). Нужно минимум 2.";
        for (UUID id : queues.get(mode)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) p.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.AQUA));
        }
    }

    private static void announce(ServerLevel level, String message) {
        for (ServerPlayer p : level.players()) p.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.GOLD));
    }

    private static boolean isMode(String mode) {
        for (String[] entry : MODES) if (entry[0].equals(mode)) return true;
        return false;
    }

    private void buildArena(ServerLevel level, BlockPos c, String mode) {
        var floor = switch (mode) {
            case "tntrun" -> Blocks.TNT.defaultBlockState();
            case "bridge" -> Blocks.WHITE_WOOL.defaultBlockState();
            case "maze" -> Blocks.MOSS_BLOCK.defaultBlockState();
            case "treasure" -> Blocks.SANDSTONE.defaultBlockState();
            case "parkour" -> Blocks.LIME_CONCRETE.defaultBlockState();
            case "sniper" -> Blocks.BLUE_CONCRETE.defaultBlockState();
            case "buildbattle" -> Blocks.QUARTZ_BLOCK.defaultBlockState();
            case "quiz" -> Blocks.YELLOW_CONCRETE.defaultBlockState();
            case "knockback" -> Blocks.PURPLE_CONCRETE.defaultBlockState();
            default -> Blocks.STONE_BRICKS.defaultBlockState();
        };
        for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
            level.setBlock(c.offset(dx, -1, dz), floor, 3);
            if (Math.abs(dx) == 10 || Math.abs(dz) == 10)
                for (int h = 0; h < 3; h++) level.setBlock(c.offset(dx, h, dz), Blocks.GLASS.defaultBlockState(), 3);
        }
        if (mode.equals("parkour")) {
            for (int i = 1; i <= 7; i++) level.setBlock(c.offset(-7 + i * 2, i, 0), Blocks.LIME_CONCRETE.defaultBlockState(), 3);
        } else if (mode.equals("bridge")) {
            for (int i = -8; i <= 8; i++) level.setBlock(c.offset(i, 0, 0), Blocks.WHITE_WOOL.defaultBlockState(), 3);
        } else if (mode.equals("maze")) {
            for (int i = -7; i <= 7; i += 4) for (int j = -7; j <= 7; j++)
                if (Math.abs(j) > 1) level.setBlock(c.offset(i, 0, j), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 3);
        } else if (mode.equals("sniper") || mode.equals("pvp") || mode.equals("knockback")) {
            for (int dx : new int[]{-6, 6}) for (int dz : new int[]{-6, 6})
                for (int h = 0; h < 3; h++) level.setBlock(c.offset(dx, h, dz), Blocks.COBBLESTONE.defaultBlockState(), 3);
        } else if (mode.equals("treasure")) {
            level.setBlock(c.offset(0, 0, 0), Blocks.GOLD_BLOCK.defaultBlockState(), 3);
            level.setBlock(c.offset(0, 1, 0), Blocks.CHEST.defaultBlockState(), 3);
        } else if (mode.equals("quiz")) {
            for (int dx : new int[]{-4, 4}) level.setBlock(c.offset(dx, 0, 0), Blocks.EMERALD_BLOCK.defaultBlockState(), 3);
        } else if (mode.equals("tntrun")) {
            for (int dx = -8; dx <= 8; dx += 4) for (int dz = -8; dz <= 8; dz += 4)
                level.setBlock(c.offset(dx, 0, dz), Blocks.TNT.defaultBlockState(), 3);
        }
    }

    private void giveKit(ServerPlayer p, String mode) {
        switch (mode) {
            case "pvp" -> { give(p, Items.IRON_SWORD); give(p, Items.IRON_CHESTPLATE); give(p, Items.COOKED_BEEF, 16); }
            case "sniper" -> { give(p, Items.BOW); give(p, Items.ARROW, 64); }
            case "parkour" -> {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 7200, 1));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 7200, 1));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 7200, 0));
            }
            case "buildbattle" -> { give(p, Items.OAK_PLANKS, 64); give(p, Items.BRICKS, 64); give(p, Items.GLASS, 64); give(p, Items.WHITE_WOOL, 64); }
            case "tntrun" -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 7200, 1));
            case "knockback" -> { give(p, Items.STICK); give(p, Items.COOKED_BEEF, 8); }
            case "quiz" -> give(p, Items.PAPER);
            case "bridge" -> { give(p, Items.WHITE_WOOL, 64); give(p, Items.STONE, 64); }
            case "treasure" -> { give(p, Items.IRON_PICKAXE); give(p, Items.TORCH, 32); }
            case "maze" -> { give(p, Items.COMPASS); give(p, Items.TORCH, 16); }
        }
    }

    private static void give(ServerPlayer p, Item item) { give(p, item, 1); }
    private static void give(ServerPlayer p, Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    private static class Match {
        final String mode;
        final ServerLevel level;
        final BlockPos center;
        final Set<UUID> players = new LinkedHashSet<>();
        Match(String mode, ServerLevel level, BlockPos center) {
            this.mode = mode; this.level = level; this.center = center;
        }
    }
}
