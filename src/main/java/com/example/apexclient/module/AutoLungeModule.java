package com.example.apexclient.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;

public class AutoLungeModule extends Module {
    private boolean wasAttackPressed = false;
    private int previousSlot = -1;
    private boolean hasSwapped = false;

    public AutoLungeModule() {
        super("Auto Lunge", "Combat");
    }

    @Override
    protected void onEnable() {
        wasAttackPressed = false;
        previousSlot = -1;
        hasSwapped = false;
    }

    @Override
    protected void onDisable() {
        wasAttackPressed = false;
        previousSlot = -1;
        hasSwapped = false;
    }

    @Override
    public void tick(MinecraftClient client) {
        if (!isEnabled()) {
            return;
        }

        if (client == null || client.player == null || client.world == null || client.interactionManager == null) {
            return;
        }

        ClientPlayerEntity player = client.player;
        boolean attackPressed = client.options.attackKey.isPressed();

        // Detect the first frame of the attack click
        if (attackPressed && !wasAttackPressed) {
            tryAutoLunge(client, player);
        }

        wasAttackPressed = attackPressed;

        // Restore original slot after the attack tick
        if (hasSwapped) {
            restoreSlot(player);
            hasSwapped = false;
        }
    }

    private void tryAutoLunge(MinecraftClient client, ClientPlayerEntity player) {
        ItemStack heldItem = player.getMainHandStack();

        // Check if holding valid lunge trigger items
        if (!isValidLungeTrigger(heldItem)) {
            return;
        }

        // Find trident slot
        int tridentSlot = findTridentSlot(player);
        if (tridentSlot == -1) {
            return;
        }

        // Save current slot
        previousSlot = player.getInventory().getSelectedSlot();

        // Swap to trident instantly
        player.getInventory().setSelectedSlot(tridentSlot);
        if (player.networkHandler != null) {
            player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(tridentSlot));
        }

        hasSwapped = true;
    }

    private boolean isValidLungeTrigger(ItemStack stack) {
        if (stack.isEmpty()) {
            return true; // Empty hand
        }

        // Ender pearl
        if (stack.isOf(Items.ENDER_PEARL)) {
            return true;
        }

        // Wind charge
        if (stack.isOf(Items.WIND_CHARGE)) {
            return true;
        }

        // Steak (cooked beef)
        if (stack.isOf(Items.COOKED_BEEF)) {
            return true;
        }

        return false;
    }

    private void restoreSlot(ClientPlayerEntity player) {
        if (previousSlot >= 0 && previousSlot <= 8) {
            player.getInventory().setSelectedSlot(previousSlot);
            if (player.networkHandler != null) {
                player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(previousSlot));
            }
        }
        previousSlot = -1;
    }

    private int findTridentSlot(ClientPlayerEntity player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                // Checks for any version 1.21.11 spear variant
                if (stack.isOf(Items.WOODEN_SPEAR) || 
                    stack.isOf(Items.STONE_SPEAR) || 
                    stack.isOf(Items.COPPER_SPEAR) || 
                    stack.isOf(Items.IRON_SPEAR) || 
                    stack.isOf(Items.GOLDEN_SPEAR) || 
                    stack.isOf(Items.DIAMOND_SPEAR) || 
                    stack.isOf(Items.NETHERITE_SPEAR)) {
                    return i;
                }
            }
        }
        return -1;
    }
}
