package com.example.apexclient.module;

import com.example.apexclient.ApexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public class AutoLungeModule extends Module {

    /**
     * Tracks the current state of the auto-lunge sequence.
     */
    private enum State {
        IDLE,
        SWAPPED_TO_SPEAR,
        ATTACKED,
        WAITING_TO_RESTORE,
        RESTORING
    }

    private State state = State.IDLE;
    private boolean wasAttackPressed = false;

    // Saved state for the lunge sequence
    private int previousSlot = -1;
    private int spearSlot = -1;
    private long actionTimeMs = 0;

    public AutoLungeModule() {
        super("Auto Lunge", "Combat");
    }

    @Override
    protected void onEnable() {
        resetState();
    }

    @Override
    protected void onDisable() {
        // If disabled mid-sequence, restore slot immediately
        if (state != State.IDLE && previousSlot >= 0 && previousSlot <= 8) {
            ClientPlayerEntity player = MinecraftClient.getInstance().player;
            if (player != null) {
                restoreSlot(player);
            }
        }
        resetState();
    }

    private void resetState() {
        state = State.IDLE;
        wasAttackPressed = false;
        previousSlot = -1;
        spearSlot = -1;
        actionTimeMs = 0;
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

        // Only detect new attack clicks when idle (rising edge detection)
        if (state == State.IDLE && attackPressed && !wasAttackPressed) {
            tryStartLunge(player);
        }
        wasAttackPressed = attackPressed;

        // Process the lunge state machine
        switch (state) {
            case SWAPPED_TO_SPEAR:
                tickSwappedToSpear(player);
                break;
            case ATTACKED:
                tickAttacked(player);
                break;
            case WAITING_TO_RESTORE:
                tickWaitingToRestore(player);
                break;
            case RESTORING:
                tickRestoring(player);
                break;
            case IDLE:
            default:
                break;
        }
    }

    /**
     * Called when the user left-clicks with a valid trigger item.
     * INSTANTLY swaps to spear (no delay - happens on the same tick as the click).
     */
    private void tryStartLunge(ClientPlayerEntity player) {
        ItemStack heldItem = player.getMainHandStack();

        // Check if holding a valid lunge trigger item
        if (!isValidLungeTrigger(heldItem)) {
            return;
        }

        // Find spear/trident slot
        int foundSpearSlot = findSpearSlot(player);
        if (foundSpearSlot == -1) {
            return;
        }

        // Save current slot
        previousSlot = player.getInventory().getSelectedSlot();
        spearSlot = foundSpearSlot;

        // INSTANTLY swap to spear (same tick as left-click)
        player.getInventory().setSelectedSlot(spearSlot);
        if (player.networkHandler != null) {
            player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(spearSlot));
        }

        // Move to next state - attack on next tick (gives server 1 tick to process swap)
        state = State.SWAPPED_TO_SPEAR;
    }

    /**
     * SWAPPED_TO_SPEAR: Perform the attack now that spear is equipped.
     */
    private void tickSwappedToSpear(ClientPlayerEntity player) {
        MinecraftClient client = MinecraftClient.getInstance();

        // Perform the attack using the now-equipped spear
        performAttack(client, player);

        // Move to attacked state
        state = State.ATTACKED;
    }

    /**
     * ATTACKED: Wait for the swap-back delay before restoring original slot.
     */
    private void tickAttacked(ClientPlayerEntity player) {
        long swapBackDelayMs = (long) ApexConfig.autoLungeSwapBackDelayMs;

        if (swapBackDelayMs <= 1) {
            // If delay is basically 0, restore immediately
            restoreSlot(player);
            state = State.IDLE;
            previousSlot = -1;
            spearSlot = -1;
        } else {
            // Schedule the restore
            actionTimeMs = System.currentTimeMillis() + swapBackDelayMs;
            state = State.WAITING_TO_RESTORE;
        }
    }

    /**
     * WAITING_TO_RESTORE: Wait for the configured delay, then restore slot.
     */
    private void tickWaitingToRestore(ClientPlayerEntity player) {
        if (System.currentTimeMillis() >= actionTimeMs) {
            restoreSlot(player);
            state = State.RESTORING;
        }
    }

    /**
     * RESTORING: One tick to ensure restore packet is sent, then go idle.
     */
    private void tickRestoring(ClientPlayerEntity player) {
        state = State.IDLE;
        previousSlot = -1;
        spearSlot = -1;
    }

    /**
     * Performs the actual attack using Minecraft's interaction manager.
     * Attacks whatever the player is looking at (entity or block).
     * Uses packets for server compatibility.
     */
    private void performAttack(MinecraftClient client, ClientPlayerEntity player) {
        if (client.interactionManager == null || client.crosshairTarget == null) {
            return;
        }

        HitResult target = client.crosshairTarget;

        // Attack entity if looking at one
        if (target.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) target;
            // Use packet for server compatibility
            if (player.networkHandler != null) {
                player.networkHandler.sendPacket(
                    PlayerInteractEntityC2SPacket.attack(entityHit.getEntity(), player.isSneaking()));
            }
            player.swingHand(Hand.MAIN_HAND);
        }
    }

    /**
     * Restores the player's hotbar slot to what it was before the lunge.
     */
    private void restoreSlot(ClientPlayerEntity player) {
        if (previousSlot >= 0 && previousSlot <= 8) {
            player.getInventory().setSelectedSlot(previousSlot);
            if (player.networkHandler != null) {
                player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(previousSlot));
            }
        }
    }

    /**
     * Checks if the held item is a valid trigger for the auto-lunge.
     * Valid: empty hand, ender pearl, wind charge, cooked beef (steak).
     */
    private boolean isValidLungeTrigger(ItemStack stack) {
        if (stack.isEmpty()) {
            return true; // Empty hand
        }
        if (stack.isOf(Items.ENDER_PEARL)) {
            return true;
        }
        if (stack.isOf(Items.WIND_CHARGE)) {
            return true;
        }
        if (stack.isOf(Items.COOKED_BEEF)) {
            return true; // Steak
        }
        return false;
    }

    /**
     * Finds the first spear/trident in the player's hotbar (slots 0-8).
     * Checks for all spear variants: wooden, stone, copper, iron, golden, diamond, netherite.
     */
    private int findSpearSlot(ClientPlayerEntity player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                if (stack.isOf(Items.WOODEN_SPEAR)
                        || stack.isOf(Items.STONE_SPEAR)
                        || stack.isOf(Items.COPPER_SPEAR)
                        || stack.isOf(Items.IRON_SPEAR)
                        || stack.isOf(Items.GOLDEN_SPEAR)
                        || stack.isOf(Items.DIAMOND_SPEAR)
                        || stack.isOf(Items.NETHERITE_SPEAR)) {
                    return i;
                }
            }
        }
        return -1;
    }
}
