package com.atlantismeetup;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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

    public static final Item WIND_ORB = registerRelic("wind_orb", Rarity.EPIC, Power.WIND, 12);
    public static final Item FROST_SIGIL = registerRelic("frost_sigil", Rarity.RARE, Power.FROST, 12);
    public static final Item STORM_COMPASS = registerRelic("storm_compass", Rarity.EPIC, Power.STORM, 14);
    public static final Item SHADOW_PENDANT = registerRelic("shadow_pendant", Rarity.EPIC, Power.SHADOW, 14);
    public static final Item EMBER_LANTERN = registerRelic("ember_lantern", Rarity.RARE, Power.EMBER, 16);
    public static final Item CRYSTAL_LENS = registerRelic("crystal_lens", Rarity.EPIC, Power.CRYSTAL, 16);

    public static final ResourceKey<CreativeModeTab> ATLANTIS_TAB_KEY =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("atlantis_meetup"));

    public static final CreativeModeTab ATLANTIS_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            ATLANTIS_TAB_KEY,
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.atlantismeetup.atlantis_meetup"))
                    .icon(() -> new ItemStack(WIND_ORB))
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

        MeetupCommands.register();
        System.out.println("[Atlantis MeetUp] Six exploration relics are ready.");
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
                switch (power) {
                    case WIND -> {
                        Vec3 velocity = player.getDeltaMovement();
                        player.setDeltaMovement(velocity.x, Math.max(velocity.y, 0.92), velocity.z);
                        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0));
                    }
                    case FROST -> {
                        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1));
                        player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 120, 1));
                    }
                    case STORM -> {
                        Vec3 look = player.getLookAngle();
                        Vec3 horizontal = new Vec3(look.x, 0.0, look.z);
                        if (horizontal.lengthSqr() > 0.0001) horizontal = horizontal.normalize();
                        player.addDeltaMovement(horizontal.scale(1.35).add(0.0, 0.12, 0.0));
                    }
                    case SHADOW -> {
                        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
                        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 0));
                    }
                    case EMBER -> {
                        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0));
                        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0));
                    }
                    case CRYSTAL -> {
                        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 320, 0));
                        player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 200, 0));
                    }
                }
                player.getCooldowns().addCooldown(stack, cooldownTicks);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.8f, 0.9f + level.random.nextFloat() * 0.2f);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
