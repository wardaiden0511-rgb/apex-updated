package com.example.apexclient.module;

import com.example.apexclient.ApexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;

public class TriggerBotModule extends Module {

    private static final double MAX_REACH    = 3.0;
    private static final double MAX_REACH_SQ = MAX_REACH * MAX_REACH;

    // Attack-type priority scores (higher = better)
    private static final double SCORE_CRIT        = 1000.0;
    private static final double SCORE_SPRINT_HIT  = 500.0;
    private static final double SCORE_NORMAL_HIT  = 0.0;

    private LivingEntity currentTarget       = null;
    private long         nextAttackTimeMs    = 0;
    private boolean      wasCooledDownLastTick = false;
    private int          lastHeldItemHash    = -1;
    private long         lastAttackTimeMs    = 0;
    private static final long MIN_ATTACK_INTERVAL_MS = 95; // Minimum time between attacks (slightly under sword speed)

    public TriggerBotModule() {
        super("Triggerbot", "Combat");
    }

    @Override
    protected void onEnable() {
        resetState();
    }

    @Override
    protected void onDisable() {
        resetState();
    }

    private void resetState() {
        currentTarget         = null;
        nextAttackTimeMs      = 0;
        wasCooledDownLastTick = false;
        lastHeldItemHash      = -1;
        lastAttackTimeMs      = 0;
    }

    @Override
    public void tick(MinecraftClient client) {
        if (!isEnabled()) return;
        if (client == null || client.player == null || client.world == null
                || client.interactionManager == null) {
            currentTarget = null;
            return;
        }

        ClientPlayerEntity player = client.player;

        // ── Weapon-swap detection ──────────────────────────────────────
        int currentItemHash = getHeldItemHash(player);
        if (currentItemHash != lastHeldItemHash) {
            lastHeldItemHash      = currentItemHash;
            wasCooledDownLastTick = false;
            nextAttackTimeMs      = 0;
        }

        // ── Weapon filter ──────────────────────────────────────────────
        if (ApexConfig.triggerBotWeaponOnly && !isHoldingWeapon(player)) {
            currentTarget = null;
            return;
        }

        // ── Minimum attack interval to prevent spam ────────────────────
        long now = System.currentTimeMillis();
        if (now - lastAttackTimeMs < MIN_ATTACK_INTERVAL_MS) {
            return;
        }

        // ── Cooldown gate: must be FULLY recharged (1.0) ──────────────
        float cooldown  = player.getAttackCooldownProgress(0.0F);
        boolean cooledDown = cooldown >= 1.0F;

        if (!cooledDown) {
            wasCooledDownLastTick = false;
            return;
        }

        // ── Crit priority: if enabled, only attack when we can crit ────
        if (ApexConfig.triggerBotCritPriority && !canCrit(player)) {
            // Wait until we can crit - don't reset cooldown state,
            // just return and check again next tick
            return;
        }

        // ── Rising edge: schedule the random delay once per recharge ──
        if (!wasCooledDownLastTick) {
            wasCooledDownLastTick = true;
            long delay = (long) getRandomDelayMs();
            nextAttackTimeMs = now + delay;
            return;
        }

        // ── Wait out the random delay ──────────────────────────────────
        if (System.currentTimeMillis() < nextAttackTimeMs) {
            return;
        }

        // ── Re-check cooldown (paranoid: could have attacked in between)
        if (player.getAttackCooldownProgress(0.0F) < 1.0F) {
            wasCooledDownLastTick = false;
            return;
        }

        // ── Re-check crit priority after delay ─────────────────────────
        if (ApexConfig.triggerBotCritPriority && !canCrit(player)) {
            wasCooledDownLastTick = false;
            return;
        }

        // ── Find target, preferring crits > sprint hits > normal ───────
        LivingEntity target = getTarget(client, player);
        if (target == null) {
            currentTarget = null;
            return;
        }

        // ── Final spam guard: ensure we haven't attacked too recently ──
        if (now - lastAttackTimeMs < getWeaponCooldownMs(player)) {
            wasCooledDownLastTick = false;
            return;
        }

        // ── Attack ─────────────────────────────────────────────────────
        sendAttackPacket(player, target);
        player.swingHand(Hand.MAIN_HAND);
        currentTarget = target;
        lastAttackTimeMs = now;

        // Reset so we wait for the next full recharge before attacking again
        wasCooledDownLastTick = false;
        nextAttackTimeMs      = 0;
    }

    // ─────────────────────────────────────────────────────────────────
    // Weapon cooldown awareness
    // ─────────────────────────────────────────────────────────────────

    /**
     * Returns the minimum cooldown time in ms for the held weapon.
     * Swords: ~625ms, Axes: ~1000-1250ms, Mace: ~500ms, Trident: ~900ms
     */
    private long getWeaponCooldownMs(ClientPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        if (stack.isEmpty()) return 250;

        if (stack.getItem() instanceof SwordItem) return 625;
        if (stack.getItem() instanceof AxeItem) return 1000;
        if (stack.isOf(Items.MACE)) return 500;
        if (stack.isOf(Items.TRIDENT)) return 900;

        return 250;
    }

    // ─────────────────────────────────────────────────────────────────
    // Target selection
    // ─────────────────────────────────────────────────────────────────

    private LivingEntity getTarget(MinecraftClient client, ClientPlayerEntity player) {
        // Crosshair target takes priority when crosshair mode is on
        LivingEntity crosshair = getCrosshairTarget(client);

        if (ApexConfig.triggerBotRequireCrosshair) {
            if (crosshair == null || !isValidTarget(player, crosshair)) return null;
            return crosshair;
        }

        // Otherwise pick the highest-scoring valid target
        return findBestTarget(client, player, crosshair);
    }

    private LivingEntity getCrosshairTarget(MinecraftClient client) {
        HitResult hit = client.crosshairTarget;
        if (!(hit instanceof EntityHitResult ehr)) return null;
        Entity e = ehr.getEntity();
        return (e instanceof LivingEntity le) ? le : null;
    }

    private LivingEntity findBestTarget(MinecraftClient client, ClientPlayerEntity player,
                                        LivingEntity crosshairEntity) {
        LivingEntity best      = null;
        double       bestScore = Double.NEGATIVE_INFINITY;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity le)) continue;
            if (!isValidTarget(player, le)) continue;

            double score = scoreTarget(player, le, le == crosshairEntity);
            if (score > bestScore) {
                best      = le;
                bestScore = score;
            }
        }

        return best;
    }

    /**
     * Score a potential target.
     * Priority order: crit > sprint hit > normal hit.
     * Within the same tier, closer targets score higher.
     */
    private double scoreTarget(ClientPlayerEntity player, LivingEntity target, boolean isCrosshair) {
        double distanceSq = player.squaredDistanceTo(target);

        double baseScore;
        if (canCrit(player)) {
            baseScore = SCORE_CRIT;
        } else if (canSprintHit(player)) {
            baseScore = SCORE_SPRINT_HIT;
        } else {
            baseScore = SCORE_NORMAL_HIT;
        }

        // Small bonus for crosshair entity and for proximity
        double crosshairBonus = isCrosshair ? 200.0 : 0.0;
        double distanceScore  = -distanceSq; // closer = higher

        return baseScore + crosshairBonus + distanceScore;
    }

    /**
     * True if the player is in a state where an attack will deal a critical hit.
     * Conditions (vanilla): falling (vy < 0), not on ground, not in fluid,
     * not on ladder/vine, not blind, not sprinting (sprinting gives knockback
     * but is NOT a crit in vanilla — it cancels crits).
     */
    private boolean canCrit(ClientPlayerEntity player) {
        if (player.isOnGround())    return false;
        if (player.isSprinting())   return false; // sprint cancels crit
        if (player.isInFluid())     return false;
        if (player.isClimbing())    return false;
        if (player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS)) return false;
        // Must actually be moving downward
        return player.getVelocity().y < 0;
    }

    /**
     * True if the player is sprinting (deals knockback bonus, no damage boost
     * but still preferred over a plain hit because it knockbacks the target).
     */
    private boolean canSprintHit(ClientPlayerEntity player) {
        return player.isSprinting();
    }

    // ─────────────────────────────────────────────────────────────────
    // Validity / weapon helpers
    // ─────────────────────────────────────────────────────────────────

    private boolean isValidTarget(ClientPlayerEntity player, LivingEntity target) {
        if (target == null || target == player || !target.isAlive()) return false;

        if (player.squaredDistanceTo(target) > MAX_REACH_SQ) return false;

        if (target instanceof PlayerEntity tp) {
            if (tp.isSpectator()) return false;
        } else if (ApexConfig.triggerBotPlayersOnly) {
            return false;
        }

        if (ApexConfig.triggerBotRequireVisible && !player.canSee(target)) return false;

        return true;
    }

    private boolean isHoldingWeapon(ClientPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        if (stack.isEmpty()) return false;

        return stack.getItem() instanceof AxeItem
            || stack.getItem() instanceof SwordItem
            || stack.isOf(Items.MACE)
            || stack.isOf(Items.TRIDENT);
    }

    private int getHeldItemHash(ClientPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        return stack.isEmpty() ? 0 : stack.getItem().hashCode();
    }

    private double getRandomDelayMs() {
        double min = ApexConfig.TRIGGER_BOT_MIN_RANDOM_DELAY_MS;
        double max = ApexConfig.triggerBotRandomDelayMs;
        if (max <= min) return min;
        return min + Math.random() * (max - min);
    }

    private void sendAttackPacket(ClientPlayerEntity player, LivingEntity target) {
        if (player.networkHandler == null) return;
        player.networkHandler.sendPacket(
            PlayerInteractEntityC2SPacket.attack(target, player.isSneaking()));
    }
}
