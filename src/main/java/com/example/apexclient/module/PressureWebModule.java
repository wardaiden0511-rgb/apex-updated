package com.example.apexclient.module;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

public class PressureWebModule extends Module {
    private BlockPos lastPressurePlatePos = null;
    private boolean shouldSwapWeb = false;
    private int swapCooldownTicks = 0;

    public PressureWebModule() {
        super("Pressure Web", "Utility");
    }

    @Override
    protected void onEnable() {
        lastPressurePlatePos = null;
        shouldSwapWeb = false;
        swapCooldownTicks = 0;
    }

    @Override
    protected void onDisable() {
        lastPressurePlatePos = null;
        shouldSwapWeb = false;
        swapCooldownTicks = 0;
    }

    @Override
    public void tick(MinecraftClient client) {
        if (!isEnabled()) {
            return;
        }

        if (client == null || client.player == null || client.world == null) {
            return;
        }

        ClientPlayerEntity player = client.player;

        // Handle swap cooldown
        if (swapCooldownTicks > 0) {
            swapCooldownTicks--;
            return;
        }

        // Check if player placed a pressure plate
        HitResult hitResult = client.crosshairTarget;
        if (!(hitResult instanceof BlockHitResult blockHitResult)) {
            return;
        }

        BlockPos pos = blockHitResult.getBlockPos();
        if (isPressurePlate(client, pos)) {
            // Check if this is a new pressure plate placement
            if (lastPressurePlatePos == null || !lastPressurePlatePos.equals(pos)) {
                lastPressurePlatePos = pos;
                swapToWeb(player);
                swapCooldownTicks = (int) com.example.apexclient.ApexConfig.pressureWebSwapSpeedTicks;
            }
        }
    }

    private boolean isPressurePlate(MinecraftClient client, BlockPos pos) {
        return client.world.getBlockState(pos).getBlock() == Blocks.STONE_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.OAK_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.SPRUCE_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.BIRCH_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.JUNGLE_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.ACACIA_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.DARK_OAK_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.MANGROVE_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.CHERRY_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE
                || client.world.getBlockState(pos).getBlock() == Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE;
    }

    private void swapToWeb(ClientPlayerEntity player) {
        // Find cobweb in hotbar
        int webSlot = findCobwebSlot(player);
        if (webSlot == -1) {
            return;
        }

        // Swap to cobweb via packet and client-side (just swap, don't place)
        player.getInventory().setSelectedSlot(webSlot);
        if (player.networkHandler != null) {
            player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(webSlot));
        }
    }

    private int findCobwebSlot(ClientPlayerEntity player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.getItem() == Items.COBWEB) {
                return i;
            }
        }
        return -1;
    }
}

