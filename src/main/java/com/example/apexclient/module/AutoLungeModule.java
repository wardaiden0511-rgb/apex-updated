package com.example.apexclient.module;

import com.example.apexclient.ApexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
        WAITING_FOR_DELAY,
        ATTACKING,
        RESTORING
    }

    private State state = State.IDLE;
    private boolean wasAttackPressed = false;

    // Saved state for the lunge sequence
    private int previousSlot = -1;
    private int spearSlot = -1;
    private long swapAtTimeMs = 0;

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
        swapAtTimeMs = 0;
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
            tryStartLunge(client, player);
        }
        wasAttackPressed = attackPressed;

        // Process the lunge state machine
        switch (state) {
            case WAITING_FOR_DELAY:
                tickWaitingForDelay(player);
                break;
            case ATTACKING:
                tickAttacking(client, player);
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
     * Saves state and starts the delay timer.
     */
    private void tryStartLunge(MinecraftClient client, ClientPlayerEntity player) {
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

        // Calculate when to execute the swap (current time + configurable delay)
        long delayMs = (long) ApexConfig.autoLungeDelayMs;
        swapAtTimeMs = System.currentTimeMillis() + delayMs;

        state = State.WAITING_FOR_DELAY;
    }

    /**
     * WAITING_FOR_DELAY: Check if the delay has elapsed, then swap to spear.
     */
    private void tickWaitingForDelay(ClientPlayerEntity player) {
        if (System.currentTimeMillis() >= swapAtTimeMs) {
            // Swap to spear
            player.getInventory().setSelectedSlot(spearSlot);
            if (player.networkHandler != null) {
                player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(spearSlot));
            }
            // Move to attacking state on next tick (gives server 1 tick to process swap)
            state = State.ATTACKING;
        }
    }

    /**
     * ATTACKING: Perform the left-click attack with the spear, then schedule restore.
     */
    private void tickAttacking(MinecraftClient client, ClientPlayerEntity player) {
        // Perform the attack using the now-equipped spear
        performAttack(client, player);

        // Move to restoring state on next tick
        state = State.RESTORING;
    }

    /**
     * RESTORING: Restore the original slot and return to idle.
     */
    private void tickRestoring(ClientPlayerEntity player) {
        restoreSlot(player);
        state = State.IDLE;
        previousSlot = -1;
        spearSlot = -1;
    }

    /**
     * Performs the actual attack using Minecraft's interaction manager.
     * Attacks whatever the player is looking at (entity or block).
     */
    private void performAttack(MinecraftClient client, ClientPlayerEntity player) {
        if (client.interactionManager == null || client.crosshairTarget == null) {
            return;
        }

        HitResult target = client.crosshairTarget;

        // Attack entity if looking at one
        if (target.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) target;
            client.interactionManager.attackEntity(player, entityHit.getEntity());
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
