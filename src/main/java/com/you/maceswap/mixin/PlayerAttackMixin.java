package com.you.maceswap.mixin;

import com.you.maceswap.MaceSwapMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class PlayerAttackMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void maceswap$beforeAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (!(player instanceof ClientPlayerEntity)) return;
        ItemStack held = player.getMainHandStack();
        if (!(held.getItem() instanceof SwordItem)) return;

        boolean falling = player.fallDistance > 0.0f || player.getVelocity().y < -0.01;
        if (!falling) return;

        int maceSlot = -1;
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getStack(i).getItem() instanceof MaceItem) {
                maceSlot = i;
                break;
            }
        }
        if (maceSlot < 0 || player.getInventory().selectedSlot == maceSlot) return;

        int swordSlot = player.getInventory().selectedSlot;
        player.getInventory().selectedSlot = maceSlot;
        MaceSwapMod.LOGGER.debug("[MaceSwap] selected mace slot {}", maceSlot);

        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> {
            if (client.player != null && client.player.getInventory().selectedSlot == maceSlot) {
                client.player.getInventory().selectedSlot = swordSlot;
            }
        });
    }
}
