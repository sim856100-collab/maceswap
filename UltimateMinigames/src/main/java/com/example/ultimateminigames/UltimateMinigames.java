package com.example.ultimateminigames;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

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
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("minigames")
            .executes(ctx -> { showMenu(ctx.getSource().getPlayerOrException()); return 1; })
            .then(Commands.literal("start")
                .then(Commands.argument("mode", StringArgumentType.word())
                    .suggests((ctx, builder) -> {
                        for (String[] mode : MODES) builder.suggest(mode[0]);
                        return builder.buildFuture();
                    })
                    .executes(ctx -> startMode(ctx.getSource().getPlayerOrException(),
                        StringArgumentType.getString(ctx, "mode"))))));
    }

    private void showMenu(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            .withStyle(ChatFormatting.DARK_AQUA));
        player.sendSystemMessage(Component.literal("      ULTIMATE MINIGAMES")
            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("Выбери режим — арена создастся рядом с тобой:")
            .withStyle(ChatFormatting.YELLOW));
        for (String[] mode : MODES) {
            Component option = Component.literal("  ▶ " + mode[1])
                .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                        "/minigames start " + mode[0])));
            player.sendSystemMessage(option);
        }
        player.sendSystemMessage(Component.literal("Команда для меню: /minigames")
            .withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            .withStyle(ChatFormatting.DARK_AQUA));
    }

    private int startMode(ServerPlayer player, String rawMode) {
        String mode = rawMode.toLowerCase(Locale.ROOT);
        boolean known = false;
        for (String[] entry : MODES) if (entry[0].equals(mode)) known = true;
        if (!known) {
            player.sendSystemMessage(Component.literal("Неизвестный режим. Напиши /minigames")
                .withStyle(ChatFormatting.RED));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        int x = player.blockPosition().getX() + 28;
        int z = player.blockPosition().getZ();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        BlockPos center = new BlockPos(x, y, z);
        buildArena(level, center, mode);
        player.teleportTo(level, x + 0.5, y + 1.0, z + 0.5, player.getYRot(), player.getXRot());
        player.getInventory().clearContent();
        player.removeAllEffects();
        giveKit(player, mode);
        player.sendSystemMessage(Component.literal("Арена режима " + mode + " создана! Удачи!")
            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        return 1;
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

        // A compact 21x21 arena, generated on the surface near the player.
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                level.setBlock(c.offset(dx, -1, dz), floor, 3);
                if (Math.abs(dx) == 10 || Math.abs(dz) == 10) {
                    for (int h = 0; h < 3; h++)
                        level.setBlock(c.offset(dx, h, dz), Blocks.GLASS.defaultBlockState(), 3);
                }
            }
        }

        if (mode.equals("parkour")) {
            for (int i = 1; i <= 7; i++)
                level.setBlock(c.offset(-7 + i * 2, i, 0), Blocks.LIME_CONCRETE.defaultBlockState(), 3);
        } else if (mode.equals("bridge")) {
            for (int i = -8; i <= 8; i++)
                level.setBlock(c.offset(i, 0, 0), Blocks.WHITE_WOOL.defaultBlockState(), 3);
        } else if (mode.equals("maze")) {
            for (int i = -7; i <= 7; i += 4) {
                for (int j = -7; j <= 7; j++) {
                    if (Math.abs(j) > 1)
                        level.setBlock(c.offset(i, 0, j), Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 3);
                }
            }
        } else if (mode.equals("sniper") || mode.equals("pvp") || mode.equals("knockback")) {
            for (int dx : new int[]{-6, 6})
                for (int dz : new int[]{-6, 6})
                    for (int h = 0; h < 3; h++)
                        level.setBlock(c.offset(dx, h, dz), Blocks.COBBLESTONE.defaultBlockState(), 3);
        } else if (mode.equals("treasure")) {
            level.setBlock(c.offset(0, 0, 0), Blocks.GOLD_BLOCK.defaultBlockState(), 3);
            level.setBlock(c.offset(0, 1, 0), Blocks.CHEST.defaultBlockState(), 3);
        } else if (mode.equals("quiz")) {
            for (int dx : new int[]{-4, 4})
                level.setBlock(c.offset(dx, 0, 0), Blocks.EMERALD_BLOCK.defaultBlockState(), 3);
        } else if (mode.equals("tntrun")) {
            for (int dx = -8; dx <= 8; dx += 4)
                for (int dz = -8; dz <= 8; dz += 4)
                    level.setBlock(c.offset(dx, 0, dz), Blocks.TNT.defaultBlockState(), 3);
        }
    }

    private void giveKit(ServerPlayer p, String mode) {
        switch (mode) {
            case "pvp" -> {
                give(p, Items.IRON_SWORD); give(p, Items.IRON_CHESTPLATE);
                give(p, Items.COOKED_BEEF, 16);
            }
            case "sniper" -> {
                give(p, Items.BOW); give(p, Items.ARROW, 64);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 7200, 0));
            }
            case "parkour" -> {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 7200, 1));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 7200, 1));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 7200, 0));
            }
            case "buildbattle" -> {
                give(p, Items.OAK_PLANKS, 64); give(p, Items.BRICKS, 64);
                give(p, Items.GLASS, 64); give(p, Items.WHITE_WOOL, 64);
            }
            case "tntrun" -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 7200, 1));
            case "knockback" -> { give(p, Items.STICK); give(p, Items.COOKED_BEEF, 8); }
            case "quiz" -> give(p, Items.PAPER, 1);
            case "bridge" -> { give(p, Items.WHITE_WOOL, 64); give(p, Items.STONE, 64); }
            case "treasure" -> { give(p, Items.IRON_PICKAXE); give(p, Items.TORCH, 32); }
            case "maze" -> { give(p, Items.COMPASS); give(p, Items.TORCH, 16); }
        }
    }

    private static void give(ServerPlayer p, net.minecraft.world.item.Item item) {
        give(p, item, 1);
    }

    private static void give(ServerPlayer p, net.minecraft.world.item.Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }
}
