package com.atlantismeetup;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class AtlantisMeetUp implements ModInitializer {
    public static final String MOD_ID = "atlantismeetup";

    public static final Item WIND_ORB = registerRelic("wind_orb", Rarity.EPIC, Power.WIND, 8);
    public static final Item FROST_SIGIL = registerRelic("frost_sigil", Rarity.RARE, Power.FROST, 10);
    public static final Item STORM_COMPASS = registerRelic("storm_compass", Rarity.EPIC, Power.STORM, 10);
    public static final Item SHADOW_PENDANT = registerRelic("shadow_pendant", Rarity.EPIC, Power.SHADOW, 16);
    public static final Item EMBER_LANTERN = registerRelic("ember_lantern", Rarity.RARE, Power.EMBER, 12);
    public static final Item CRYSTAL_LENS = registerRelic("crystal_lens", Rarity.LEGENDARY, Power.CRYSTAL, 35);

    public static final ResourceKey<CreativeModeTab> ATLANTIS_TAB_KEY =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("atlantis_meetup"));

    public static final CreativeModeTab ATLANTIS_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            ATLANTIS_TAB_KEY,
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.atlantismeetup.atlantis_meetup"))
                    .icon(() -> new ItemStack(CRYSTAL_LENS))
                    .build()
    );

    private static Item registerRelic(String name, Rarity rarity, Power power, int cooldownSeconds) {
        Identifier identifier = id(name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, identifier);
        return Registry.register(BuiltInRegistries.ITEM, identifier,
                new RelicItem(new Item.Properties().setId(key).rarity(rarity), power, cooldownSeconds * 20));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(ATLANTIS_TAB_KEY).register(entries -> {
            entries.accept(WIND_ORB);
            entries.accept(FROST_SIGIL);
            entries.accept(STORM_COMPASS);
            entries.accept(SHADOW_PENDANT);
            entries.accept(EMBER_LANTERN);
            entries.accept(CRYSTAL_LENS);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                ArenaBuilder.createForWorld(server.overworld()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> {
                    ArenaBuilder.teleportToLobby(handler.getPlayer());
                    handler.getPlayer().sendSystemMessage(Component.literal(
                            "§bAtlantis MeetUp §7— добро пожаловать! Арена уже построена."));
                }));

        MeetupGame.register();
        MeetupCommands.register();
        System.out.println("[Atlantis MeetUp] Arena, capture game and six movement gadgets registered.");
    }

    private enum Power { WIND, FROST, STORM, SHADOW, EMBER, CRYSTAL }

    private static final class RelicItem extends Item {
        private final Power power;
        private final int cooldownTicks;

        private RelicItem(Properties properties, Power power, int cooldownTicks) {
            super(properties);
            this.power = power;
            this.cooldownTicks = cooldownTicks;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.PASS;

            if (!level.isClientSide()) {
                boolean alternate = player.isShiftKeyDown();
                switch (power) {
                    case WIND -> {
                        if (alternate) {
                            player.setDeltaMovement(player.getDeltaMovement().x, 1.15, player.getDeltaMovement().z);
                            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
                            notify(player, "ВОЗДУШНЫЙ ВЗЛЁТ");
                        } else {
                            dash(player, 1.75, 0.18);
                            notify(player, "ВЕТРЯНОЙ РЫВОК");
                        }
                    }
                    case FROST -> {
                        if (alternate) {
                            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0));
                            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 100, 1));
                            notify(player, "ЛЕДЯНОЕ ПАРЕНИЕ");
                        } else {
                            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));
                            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 100, 1));
                            notify(player, "СКОЛЬЖЕНИЕ");
                        }
                    }
                    case STORM -> {
                        if (alternate) {
                            player.setDeltaMovement(player.getDeltaMovement().x, 1.35, player.getDeltaMovement().z);
                            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
                            notify(player, "ГРОЗОВОЙ ПОДЪЁМ");
                        } else {
                            dash(player, 2.25, 0.08);
                            notify(player, "ШТОРМОВОЙ ИМПУЛЬС");
                        }
                    }
                    case SHADOW -> {
                        if (alternate) {
                            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 180, 0));
                            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0));
                            notify(player, "ТЕНЕВАЯ ЗАВЕСА");
                        } else {
                            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 70, 0));
                            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1));
                            notify(player, "КОРОТКОЕ СКРЫТИЕ");
                        }
                    }
                    case EMBER -> {
                        if (alternate) {
                            player.setDeltaMovement(player.getDeltaMovement().x, 1.0, player.getDeltaMovement().z);
                            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0));
                            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0));
                            notify(player, "ИСКРОВОЙ ПРЫЖОК");
                        } else {
                            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0));
                            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0));
                            notify(player, "ТЁПЛЫЙ ПОТОК");
                        }
                    }
                    case CRYSTAL -> {
                        if (player instanceof ServerPlayer serverPlayer) {
                            MeetupGame.activateCrystal(serverPlayer, alternate);
                        }
                    }
                }

                player.getCooldowns().addCooldown(stack, cooldownTicks);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.8f, 0.9f + level.random.nextFloat() * 0.2f);
            }
            return InteractionResult.SUCCESS;
        }

        private static void dash(Player player, double horizontalPower, double lift) {
            Vec3 look = player.getLookAngle();
            Vec3 horizontal = new Vec3(look.x, 0.0, look.z);
            if (horizontal.lengthSqr() > 0.0001) horizontal = horizontal.normalize();
            Vec3 old = player.getDeltaMovement();
            player.setDeltaMovement(old.x + horizontal.x * horizontalPower,
                    Math.max(old.y, lift),
                    old.z + horizontal.z * horizontalPower);
        }

        private static void notify(Player player, String text) {
            player.displayClientMessage(Component.literal("§b✦ §f" + text), true);
        }
    }
}
