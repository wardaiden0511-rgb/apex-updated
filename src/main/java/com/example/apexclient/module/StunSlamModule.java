package com.example.apexclient.module;

import com.example.apexclient.ApexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public class StunSlamModule extends Module {
    private PlayerEntity queuedTarget = null;
    private long queuedAttackTimeMs = 0L;
    private boolean wasAttackPressed = false;
    private int attackCount = 0;
    private int previousSlot = -1;

    public StunSlamModule() {
        super("Stun Slam", "Combat");
    }

    @Override
    protected void onEnable() {
        queuedTarget = null;
        queuedAttackTimeMs = 0L;
        wasAttackPressed = false;
        attackCount = 0;
        previousSlot = -1;
    }

    @Override
    protected void onDisable() {
        queuedTarget = null;
        queuedAttackTimeMs = 0L;
        wasAttackPressed = false;
        attackCount = 0;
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
            tryQueueStunSlam(client, player);
        }

        wasAttackPressed = attackPressed;

        runQueuedAttack(client, player);
    }

    private void tryQueueStunSlam(MinecraftClient client, ClientPlayerEntity player) {
        if (!isHoldingAxe(player)) {
            return;
        }

        PlayerEntity target = getCrosshairPlayerTarget(client);
        if (target == null) {
            return;
        }

        // Queue the double-click combo: axe hit -> swap to mace -> mace hit
        double delayMs = Math.max(10.0, Math.min(200.0, ApexConfig.stunSlamSwapDelayMs));
        queuedTarget = target;
        queuedAttackTimeMs = System.currentTimeMillis() + Math.round(delayMs);
        attackCount = 0;
        previousSlot = player.getInventory().getSelectedSlot();
    }

    private void runQueuedAttack(MinecraftClient client, ClientPlayerEntity player) {
        if (queuedTarget == null) {
            return;
        }

        if (System.currentTimeMillis() < queuedAttackTimeMs) {
            return;
        }

        PlayerEntity target = queuedTarget;
        attackCount++;

        // First attack: still holding axe (shield break)
        if (attackCount == 1) {
            // Swap to mace for the second hit
            int maceSlot = findMaceSlot(player);
            if (maceSlot != -1) {
                player.getInventory().setSelectedSlot(maceSlot);
                if (player.networkHandler != null) {
                    player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(maceSlot));
                }
            }
            // Schedule the second attack
            double delayMs = Math.max(10.0, Math.min(200.0, ApexConfig.stunSlamSwapDelayMs));
            queuedAttackTimeMs = System.currentTimeMillis() + Math.round(delayMs);
            return;
        }

        // Second attack: now holding mace (the slam)
        if (attackCount >= 2) {
            if (!target.isAlive() || target.isSpectator()) {
                resetCombo();
                return;
            }

            // Safety distance check
            if (player.squaredDistanceTo(target) > 36.0) {
                resetCombo();
                return;
            }

            client.interactionManager.attackEntity(player, target);
            player.swingHand(Hand.MAIN_HAND);

            // Restore previous slot
            if (previousSlot >= 0 && previousSlot <= 8) {
                player.getInventory().setSelectedSlot(previousSlot);
                if (player.networkHandler != null) {
                    player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(previousSlot));
                }
            }

            resetCombo();
            return;
        }
    }

    private void resetCombo() {
        queuedTarget = null;
        queuedAttackTimeMs = 0L;
        attackCount = 0;
        previousSlot = -1;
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
