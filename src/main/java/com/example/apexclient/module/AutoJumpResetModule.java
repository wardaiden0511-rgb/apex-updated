package com.example.apexclient.module;

import com.example.apexclient.ApexConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

import java.util.Random;

/**
 * Auto Jump Reset — jumps the instant the player takes damage to counter knockback.
 *
 * Detection: player.hurtTime resets to 10 on the exact tick damage is applied.
 * We watch for that rising edge and immediately call player.jump() so the jump
 * cancels/reduces the knockback momentum before it carries.
 */
public class AutoJumpResetModule extends Module {

    // Minecraft sets hurtTime to this value on the damage tick
    private static final int HURT_TIME_ON_HIT = 10;

    // Minimum ticks between jump-resets to avoid chaining on rapid hits
    private static final int JUMP_COOLDOWN_TICKS = 6;

    private int  lastHurtTime = 0;
    private int  cooldown     = 0;
    private final Random random = new Random();

    public AutoJumpResetModule() {
        super("Auto Jump Reset", "Utility");
    }

    @Override
    protected void onEnable() {
        lastHurtTime = 0;
        cooldown     = 0;
    }

    @Override
    protected void onDisable() {
        lastHurtTime = 0;
        cooldown     = 0;
    }

    @Override
    public void tick(MinecraftClient client) {
        if (!isEnabled()) return;

        ClientPlayerEntity player = client.player;
        if (player == null) return;

        if (cooldown > 0) {
            cooldown--;
            lastHurtTime = player.hurtTime;
            return;
        }

        int currentHurtTime = player.hurtTime;

        // Damage tick: hurtTime jumps back to 10 (rising edge)
        boolean justHurt = currentHurtTime == HURT_TIME_ON_HIT
                        && lastHurtTime != HURT_TIME_ON_HIT;

        if (justHurt) {
            // Apply miss-chance for anti-cheat variance
            double missChance = ApexConfig.autoJumpResetMissChance;
            boolean shouldMiss = missChance > 0.0 && random.nextDouble() * 100.0 < missChance;

            if (!shouldMiss) {
                player.jump();
                cooldown = JUMP_COOLDOWN_TICKS;
            }
        }

        lastHurtTime = currentHurtTime;
    }
}
