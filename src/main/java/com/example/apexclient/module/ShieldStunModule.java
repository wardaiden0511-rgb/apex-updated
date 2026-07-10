package com.example.apexclient.module;

import com.example.apexclient.ApexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public class ShieldStunModule extends Module {
    private PlayerEntity queuedTarget = null;
    private long queuedAttackTimeMs = 0L;
    private boolean wasAttackPressed = false;
    private int attackCount = 0;

    public ShieldStunModule() {
        super("Shield Stun", "Combat");
    }

    @Override
    protected void onEnable() {
        queuedTarget = null;
        queuedAttackTimeMs = 0L;
        wasAttackPressed = false;
        attackCount = 0;
    }

    @Override
    protected void onDisable() {
        queuedTarget = null;
        queuedAttackTimeMs = 0L;
        wasAttackPressed = false;
        attackCount = 0;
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
            tryQueueShieldStun(client, player);
        }

        wasAttackPressed = attackPressed;

        runQueuedAttack(client, player);
    }

    private void tryQueueShieldStun(MinecraftClient client, ClientPlayerEntity player) {
        if (!isHoldingAxe(player)) {
            return;
        }

        PlayerEntity target = getCrosshairPlayerTarget(client);
        if (target == null) {
            return;
        }

        // Queue the double-click attack regardless of shield status
        // This ensures it works even if shield breaks on first hit
        double delayMs = Math.max(10.0, Math.min(100.0, ApexConfig.shieldStunDoubleClickDelayMs));
        queuedTarget = target;
        queuedAttackTimeMs = System.currentTimeMillis() + Math.round(delayMs);
        attackCount = 0;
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

        // Only do the second attack (double-click)
        if (attackCount >= 2) {
            queuedTarget = null;
            queuedAttackTimeMs = 0L;
            attackCount = 0;
            return;
        }

        // Schedule the next attack
        double delayMs = Math.max(10.0, Math.min(100.0, ApexConfig.shieldStunDoubleClickDelayMs));
        queuedAttackTimeMs = System.currentTimeMillis() + Math.round(delayMs);

        if (!target.isAlive() || target.isSpectator()) {
            queuedTarget = null;
            attackCount = 0;
            return;
        }

        // Safety distance check. 36.0 = 6 blocks squared.
        if (player.squaredDistanceTo(target) > 36.0) {
            queuedTarget = null;
            attackCount = 0;
            return;
        }

        if (!isHoldingAxe(player)) {
            queuedTarget = null;
            attackCount = 0;
            return;
        }

        client.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
    }

    private boolean isHoldingAxe(ClientPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        return !stack.isEmpty() && stack.getItem() instanceof AxeItem;
    }

    private boolean isBlockingWithShield(PlayerEntity target) {
        if (!target.isBlocking()) {
            return false;
        }

        ItemStack activeStack = target.getActiveItem();
        return !activeStack.isEmpty() && activeStack.isOf(Items.SHIELD);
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
}