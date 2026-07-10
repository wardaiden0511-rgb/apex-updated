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

        // Perform the first axe hit immediately (shield break)
        sendAttackPacket(player, target);
        player.swingHand(Hand.MAIN_HAND);

        // Queue the follow-up attack
        double delayMs = Math.max(5.0, Math.min(200.0, ApexConfig.shieldStunDoubleClickDelayMs));
        queuedTarget = target;
        queuedAttackTimeMs = System.currentTimeMillis() + Math.round(delayMs);
        attackCount = 1;
    }

    private void runQueuedAttack(MinecraftClient client, ClientPlayerEntity player) {
        if (queuedTarget == null) {
            return;
        }

        if (System.currentTimeMillis() < queuedAttackTimeMs) {
            return;
        }

        PlayerEntity target = queuedTarget;

        if (!target.isAlive() || target.isSpectator()) {
            resetQueue();
            return;
        }

        // Safety distance check. 36.0 = 6 blocks squared.
        if (player.squaredDistanceTo(target) > 36.0) {
            resetQueue();
            return;
        }

        if (!isHoldingAxe(player)) {
            resetQueue();
            return;
        }

        // Perform the follow-up attack via packet (server-safe)
        sendAttackPacket(player, target);
        player.swingHand(Hand.MAIN_HAND);

        resetQueue();
    }

    private void resetQueue() {
        queuedTarget = null;
        queuedAttackTimeMs = 0L;
        attackCount = 0;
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
