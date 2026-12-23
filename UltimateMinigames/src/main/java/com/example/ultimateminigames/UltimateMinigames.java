package com.example.ultimateminigames;

import com.mojang.brigadier.Command;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(UltimateMinigames.MOD_ID)
public class UltimateMinigames {
    public static final String MOD_ID = "ultimateminigames";

    public UltimateMinigames() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            net.minecraft.commands.Commands.literal("minigames")
                .executes(context -> {
                    context.getSource().sendSuccess(
                        () -> Component.literal("=== Ultimate Minigames ===").withStyle(ChatFormatting.GOLD),
                        false
                    );
                    context.getSource().sendSuccess(
                        () -> Component.literal("Available modes:").withStyle(ChatFormatting.YELLOW),
                        false
                    );
                    context.getSource().sendSuccess(() -> Component.literal("• PvP Arena"), false);
                    context.getSource().sendSuccess(() -> Component.literal("• Parkour"), false);
                    context.getSource().sendSuccess(() -> Component.literal("• TNT Run"), false);
                    context.getSource().sendSuccess(() -> Component.literal("• Knockback"), false);
                    context.getSource().sendSuccess(() -> Component.literal("• Build Battle"), false);
                    context.getSource().sendSuccess(
                        () -> Component.literal("More minigames and playable arenas are coming in the next build.")
                            .withStyle(ChatFormatting.GRAY),
                        false
                    );
                    return Command.SINGLE_SUCCESS;
                })
        );
    }
}
