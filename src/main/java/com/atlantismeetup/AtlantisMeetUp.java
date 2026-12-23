package com.atlantismeetup;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class AtlantisMeetUp implements ModInitializer {
    public static final String MOD_ID = "atlantismeetup";

    public static final Item WIND_MACE = registerItem("wind_mace", "Ветреная булава");
    public static final Item ICE_BLADE = registerItem("ice_blade", "Ледяной клинок");
    public static final Item STORM_AXE = registerItem("storm_axe", "Грозовой топор");
    public static final Item SHADOW_DAGGER = registerItem("shadow_dagger", "Теневой кинжал");
    public static final Item LAVA_STAFF = registerItem("lava_staff", "Посох лавы");
    public static final Item CRYSTAL_BOW = registerItem("crystal_bow", "Кристальный лук");

    public static final ResourceKey<CreativeModeTab> ATLANTIS_TAB_KEY =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("atlantis_meetup"));
    public static final CreativeModeTab ATLANTIS_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            ATLANTIS_TAB_KEY,
            FabricItemGroup.builder()
                    .title(Component.literal("Atlantis MeetUp"))
                    .icon(() -> new ItemStack(WIND_MACE))
                    .build()
    );

    private static Item registerItem(String name, String displayName) {
        Identifier identifier = id(name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, identifier);
        return Registry.register(BuiltInRegistries.ITEM, identifier,
                new Item(new Item.Properties().setId(key)));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(ATLANTIS_TAB_KEY).register(entries -> {
            entries.accept(WIND_MACE);
            entries.accept(ICE_BLADE);
            entries.accept(STORM_AXE);
            entries.accept(SHADOW_DAGGER);
            entries.accept(LAVA_STAFF);
            entries.accept(CRYSTAL_BOW);
        });
        System.out.println("[Atlantis MeetUp] Relics registered.");
    }
}
