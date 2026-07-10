package com.example.apexclient.module;

import com.example.apexclient.ApexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public class StunSlamModule extends Module {
    private PlayerEntity queuedTarget = null;
    private long queuedActionTimeMs = 0L;
    private boolean wasAttackPressed = false;
    private int step = 0;
    private int previousSlot = -1;

    public StunSlamModule() {
        super("Stun Slam", "Combat");
    }

    @Override
    protected void onEnable() {
        resetState();
    }

    @Override
    protected void onDisable() {
        // If disabled mid-combo, try to restore slot immediately
        if (previousSlot >= 0 && previousSlot <= 8) {
            ClientPlayerEntity player = MinecraftClient.getInstance().player;
            if (player != null) {
                restoreSlot(player);
            }
        }
        resetState();
    }

    private void resetState() {
        queuedTarget = null;
        queuedActionTimeMs = 0L;
        wasAttackPressed = false;
        step = 0;
        previousSlot = -1;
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

        // Detect the first frame of the attack click.
        if (attackPressed && !wasAttackPressed) {
            tryStartCombo(client, player);
        }
        wasAttackPressed = attackPressed;

        processCombo(client, player);
    }

    private void tryStartCombo(MinecraftClient client, ClientPlayerEntity player) {
        if (!isHoldingAxe(player)) {
            return;
        }

        PlayerEntity target = getCrosshairPlayerTarget(client);
        if (target == null) {
            return;
        }

        // Step 0: Perform the axe hit immediately (shield break)
        // Use packet for server compatibility
        sendAttackPacket(player, target);
        player.swingHand(Hand.MAIN_HAND);

        // Save state and schedule mace swap
        previousSlot = player.getInventory().getSelectedSlot();
        queuedTarget = target;
        step = 1;

        // Schedule when to swap to mace
        double delayMs = Math.max(1.0, Math.min(200.0, ApexConfig.stunSlamSwapDelayMs));
        queuedActionTimeMs = System.currentTimeMillis() + Math.round(delayMs);
    }

    private void processCombo(MinecraftClient client, ClientPlayerEntity player) {
        if (queuedTarget == null || step == 0) {
            return;
        }

        if (System.currentTimeMillis() < queuedActionTimeMs) {
            return;
        }

        PlayerEntity target = queuedTarget;

        // Validate target still valid
        if (!target.isAlive() || target.isSpectator()) {
            restoreSlot(player);
            resetState();
            return;
        }

        // Safety distance check (6 blocks = 36 squared)
        if (player.squaredDistanceTo(target) > 36.0) {
            restoreSlot(player);
            resetState();
            return;
        }

        if (step == 1) {
            // Step 1: Swap to mace
            int maceSlot = findMaceSlot(player);
            if (maceSlot != -1) {
                player.getInventory().setSelectedSlot(maceSlot);
                if (player.networkHandler != null) {
                    player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(maceSlot));
                }
            }

            // Schedule the mace attack for next tick (gives server time to register swap)
            step = 2;
            queuedActionTimeMs = System.currentTimeMillis() + 25; // ~1.5 ticks for server to process
            return;
        }

        if (step == 2) {
            // Step 2: Perform the mace slam attack via packet (server-safe)
            sendAttackPacket(player, target);
            player.swingHand(Hand.MAIN_HAND);

            // Step 3: Schedule slot restore
            step = 3;
            queuedActionTimeMs = System.currentTimeMillis() + 25;
            return;
        }

        if (step == 3) {
            // Step 3: Restore previous slot
            restoreSlot(player);
            resetState();
        }
    }

    private void restoreSlot(ClientPlayerEntity player) {
        if (previousSlot >= 0 && previousSlot <= 8) {
            player.getInventory().setSelectedSlot(previousSlot);
            if (player.networkHandler != null) {
                player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(previousSlot));
            }
        }
    }

    private void sendAttackPacket(ClientPlayerEntity player, PlayerEntity target) {
        if (player.networkHandler == null) return;
        player.networkHandler.sendPacket(
            PlayerInteractEntityC2SPacket.attack(target, player.isSneaking()));
    }

    private boolean isHoldingAxe(ClientPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        return !stack.isEmpty() && stack.getItem() instanceof AxeItem;
    }

    private PlayerEntity getCrosshairPlayerTarget(MinecraftClient client) {
        HitResult hitResult = client.crosshairTarget;

        if (!(hitResult instanceof EntityHitResult entityHitResult)) {
            return null;
        }

        Entity entity = entityHitResult.getEntity();

        if (!(entity instanceof PlayerEntity target)) {
            return null;
        }

        if (target == client.player) {
            return null;
        }

        if (!target.isAlive() || target.isSpectator()) {
            return null;
        }

        return target;
    }

    private int findMaceSlot(ClientPlayerEntity player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.isOf(Items.MACE)) return i;
        }
        return -1;
    }
}
