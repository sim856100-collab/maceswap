package com.atlantismeetup;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelData;

import java.util.Set;

public final class ArenaBuilder {
    private static final int CENTER_FROM_SPAWN = 62;

    private ArenaBuilder() {}

    public static void createForWorld(ServerLevel level) {
        BlockPos oldSpawn = level.getRespawnData().pos();
        BlockPos expectedCenter = new BlockPos(
                oldSpawn.getX(), oldSpawn.getY() - 1, oldSpawn.getZ() + CENTER_FROM_SPAWN);
        if (level.getBlockState(expectedCenter.above(2)).is(Blocks.BEACON)) return;

        int floorY = Math.max(level.getMinBuildHeight() + 8,
                Math.min(oldSpawn.getY() + 12, level.getMaxBuildHeight() - 24));
        BlockPos center = new BlockPos(oldSpawn.getX(), floorY, oldSpawn.getZ() + 88);
        build(level, center);

        BlockPos lobbySpawn = new BlockPos(center.getX(), floorY + 1, center.getZ() - CENTER_FROM_SPAWN);
        level.setRespawnData(LevelData.RespawnData.of(level.dimension(), lobbySpawn, 0.0F, 0.0F));
    }

    public static BlockPos getCenter(ServerLevel level) {
        BlockPos spawn = level.getRespawnData().pos();
        return new BlockPos(spawn.getX(), spawn.getY() - 1, spawn.getZ() + CENTER_FROM_SPAWN);
    }

    public static void rebuild(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        build(level, getCenter(level));
        teleportToLobby(player);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§bAtlantis §7— арена перестроена. Спавн находится в лобби."));
    }

    public static void teleportToLobby(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos spawn = level.getRespawnData().pos();
        player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                Set.of(), 0.0F, 0.0F, true);
    }

    public static void teleportToSide(ServerPlayer player, boolean leftSide) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos center = getCenter(level);
        int x = center.getX() + (leftSide ? -18 : 18);
        player.teleportTo(level, x + 0.5, center.getY() + 1.0, center.getZ() + 0.5,
                Set.of(), leftSide ? 90.0F : -90.0F, 0.0F, true);
    }

    private static void build(ServerLevel level, BlockPos center) {
        int cx = center.getX();
        int y = center.getY();
        int cz = center.getZ();

        for (int x = -26; x <= 26; x++) {
            for (int z = -26; z <= 26; z++) {
                int distanceSquared = x * x + z * z;
                if (distanceSquared > 26 * 26) continue;

                for (int dy = 1; dy <= 10; dy++) put(level, cx + x, y + dy, cz + z, Blocks.AIR);
                put(level, cx + x, y - 2, cz + z, Blocks.DARK_PRISMARINE);
                put(level, cx + x, y - 1, cz + z, Blocks.PRISMARINE_BRICKS);
                Block surface = ((x + z) & 3) == 0 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS;
                if (distanceSquared > 22 * 22 && ((x + z) & 1) == 0) surface = Blocks.POLISHED_DEEPSLATE;
                put(level, cx + x, y, cz + z, surface);

                if (distanceSquared >= 24 * 24) {
                    put(level, cx + x, y + 1, cz + z, Blocks.CYAN_STAINED_GLASS);
                    put(level, cx + x, y + 2, cz + z, Blocks.CYAN_STAINED_GLASS);
                }
            }
        }

        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                put(level, cx + x, y + 1, cz + z, Blocks.PRISMARINE_BRICKS);
                if (Math.abs(x) == 5 || Math.abs(z) == 5) put(level, cx + x, y + 2, cz + z, Blocks.SEA_LANTERN);
            }
        }
        put(level, cx, y + 1, cz, Blocks.DIAMOND_BLOCK);
        put(level, cx, y + 2, cz, Blocks.BEACON);

        makeSpawnPad(level, cx - 18, y, cz, Blocks.LIGHT_BLUE_CONCRETE);
        makeSpawnPad(level, cx + 18, y, cz, Blocks.MAGENTA_CONCRETE);

        makeIsland(level, cx - 14, y + 2, cz - 14);
        makeIsland(level, cx + 14, y + 2, cz - 14);
        makeIsland(level, cx - 14, y + 2, cz + 14);
        makeIsland(level, cx + 14, y + 2, cz + 14);

        buildJumpRoute(level, cx, y + 2, cz - 14, -1);
        buildJumpRoute(level, cx, y + 2, cz + 14, 1);

        int lobbyZ = cz - CENTER_FROM_SPAWN;
        for (int x = -12; x <= 12; x++) {
            for (int z = -11; z <= 11; z++) {
                put(level, cx + x, y, lobbyZ + z,
                        ((x + z) & 3) == 0 ? Blocks.SEA_LANTERN : Blocks.QUARTZ_BLOCK);
                for (int dy = 1; dy <= 9; dy++) put(level, cx + x, y + dy, lobbyZ + z, Blocks.AIR);
            }
        }
        for (int x : new int[]{-11, 11}) {
            for (int z : new int[]{-10, 10}) {
                for (int dy = 1; dy <= 7; dy++) put(level, cx + x, y + dy, lobbyZ + z, Blocks.PRISMARINE_BRICKS);
                put(level, cx + x, y + 8, lobbyZ + z, Blocks.SEA_LANTERN);
            }
        }
        for (int x = -11; x <= 11; x++) {
            put(level, cx + x, y + 8, lobbyZ - 10, Blocks.QUARTZ_BLOCK);
            put(level, cx + x, y + 8, lobbyZ + 10, Blocks.QUARTZ_BLOCK);
        }
        for (int z = -10; z <= 10; z++) {
            put(level, cx - 11, y + 8, lobbyZ + z, Blocks.QUARTZ_BLOCK);
            put(level, cx + 11, y + 8, lobbyZ + z, Blocks.QUARTZ_BLOCK);
        }
        put(level, cx, y + 1, lobbyZ, Blocks.BEACON);
        put(level, cx, y, lobbyZ, Blocks.DIAMOND_BLOCK);

        for (int z = lobbyZ + 12; z <= cz - 27; z++) {
            for (int x = -2; x <= 2; x++) {
                put(level, cx + x, y, z, Blocks.PRISMARINE_BRICKS);
                put(level, cx + x, y + 1, z, Blocks.AIR);
                put(level, cx + x, y + 2, z, Blocks.AIR);
            }
            put(level, cx - 3, y + 1, z, Blocks.CYAN_STAINED_GLASS);
            put(level, cx + 3, y + 1, z, Blocks.CYAN_STAINED_GLASS);
        }

        for (int[] p : new int[][]{{0,-24},{0,24},{-24,0},{24,0}}) {
            for (int dy = 1; dy <= 4; dy++) put(level, cx + p[0], y + dy, cz + p[1], Blocks.PRISMARINE_BRICKS);
            put(level, cx + p[0], y + 5, cz + p[1], Blocks.SEA_LANTERN);
        }
    }

    private static void makeSpawnPad(ServerLevel level, int x, int y, int z, Block color) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                Block b = Math.abs(dx) == 3 || Math.abs(dz) == 3 ? Blocks.SEA_LANTERN : color;
                put(level, x + dx, y, z + dz, b);
            }
        }
        for (int dy = 1; dy <= 4; dy++) put(level, x, y + dy, z - 5, Blocks.PRISMARINE_BRICKS);
        put(level, x, y + 5, z - 5, Blocks.SEA_LANTERN);
    }

    private static void makeIsland(ServerLevel level, int x, int y, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                put(level, x + dx, y - 1, z + dz, Blocks.DARK_PRISMARINE);
                put(level, x + dx, y, z + dz,
                        Math.abs(dx) == 3 || Math.abs(dz) == 3 ? Blocks.SEA_LANTERN : Blocks.PRISMARINE_BRICKS);
            }
        }
        for (int dy = -4; dy <= -2; dy++) put(level, x, y + dy, z, Blocks.PURPUR_PILLAR);
        put(level, x, y + 1, z, Blocks.AMETHYST_BLOCK);
    }

    private static void buildJumpRoute(ServerLevel level, int x, int y, int z, int direction) {
        for (int step = 0; step < 5; step++) {
            int px = x + (step % 2 == 0 ? -3 : 3);
            int pz = z + direction * step * 3;
            makeIsland(level, px, y + step, pz);
        }
    }

    private static void put(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 2);
    }
}
