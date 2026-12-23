package com.example.ultimateminigames;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
        event.getDispatcher().register(Commands.literal("minigames")
            .executes(ctx -> {
                var source = ctx.getSource();
                source.sendSuccess(() -> Component.literal("=== ULTIMATE MINIGAMES ===").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
                source.sendSuccess(() -> Component.literal("Choose a challenge:").withStyle(ChatFormatting.YELLOW), false);
                source.sendSuccess(() -> Component.literal("/minigames start runner - Parkour Runner").withStyle(ChatFormatting.GREEN), false);
                source.sendSuccess(() -> Component.literal("/minigames start archer - Archer Challenge").withStyle(ChatFormatting.GREEN), false);
                source.sendSuccess(() -> Component.literal("/minigames start builder - Builder Challenge").withStyle(ChatFormatting.GREEN), false);
                source.sendSuccess(() -> Component.literal("/minigames start knockback - Knockback Duel Kit").withStyle(ChatFormatting.GREEN), false);
                source.sendSuccess(() -> Component.literal("Modes give themed kits and effects. Build an arena with friends to play!").withStyle(ChatFormatting.GRAY), false);
                return 1;
            })
            .then(Commands.literal("start")
                .then(Commands.argument("mode", StringArgumentType.word())
                    .suggests((ctx, builder) -> {
                        builder.suggest("runner");
                        builder.suggest("archer");
                        builder.suggest("builder");
                        builder.suggest("knockback");
                        return builder.buildFuture();
                    })
                    .executes(ctx -> startMode(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "mode"))))));
    }

    private int startMode(ServerPlayer player, String mode) {
        switch (mode.toLowerCase()) {
            case "runner" -> {
                player.getInventory().clearContent();
                player.removeAllEffects();
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3600, 1));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 3600, 1));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 3600, 0));
                give(player, new ItemStack(Items.COOKED_BEEF, 8));
                tell(player, "PARKOUR RUNNER: Speed, Jump Boost and Slow Falling for 3 minutes!", ChatFormatting.GREEN);
            }
            case "archer" -> {
                player.getInventory().clearContent();
                player.removeAllEffects();
                give(player, new ItemStack(Items.BOW));
                give(player, new ItemStack(Items.ARROW, 32));
                give(player, new ItemStack(Items.STONE_SWORD));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3600, 0));
                tell(player, "ARCHER CHALLENGE: Bow, 32 arrows and a sword. Good luck!", ChatFormatting.GOLD);
            }
            case "builder" -> {
                player.getInventory().clearContent();
                player.removeAllEffects();
                give(player, new ItemStack(Items.OAK_PLANKS, 64));
                give(player, new ItemStack(Items.COBBLESTONE, 64));
                give(player, new ItemStack(Items.GLASS, 32));
                give(player, new ItemStack(Items.LADDER, 16));
                give(player, new ItemStack(Items.WATER_BUCKET));
                tell(player, "BUILDER CHALLENGE: Build something amazing with your kit!", ChatFormatting.AQUA);
            }
            case "knockback" -> {
                player.getInventory().clearContent();
                player.removeAllEffects();
                give(player, new ItemStack(Items.STICK));
                give(player, new ItemStack(Items.LEATHER_BOOTS));
                give(player, new ItemStack(Items.COOKED_BEEF, 8));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3600, 0));
                tell(player, "KNOCKBACK DUEL: Use the stick to push your opponent out of the arena!", ChatFormatting.LIGHT_PURPLE);
            }
            default -> {
                tell(player, "Unknown mode. Use /minigames to see available challenges.", ChatFormatting.RED);
                return 0;
            }
        }
        return 1;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static void tell(ServerPlayer player, String message, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(message).withStyle(color));
    }
}
