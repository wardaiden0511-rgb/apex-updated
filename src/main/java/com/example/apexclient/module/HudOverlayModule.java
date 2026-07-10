package com.example.apexclient.module;

public class HudOverlayModule extends Module {
    public HudOverlayModule() {
        super("HUD Overlay", "Visual");
    }

    @Override
    protected void onEnable() {
        // Update the config when enabled
        com.example.apexclient.ApexConfig.hudOverlay = true;
        com.example.apexclient.config.ConfigManager.save();
    }

    @Override
    protected void onDisable() {
        // Update the config when disabled
        com.example.apexclient.ApexConfig.hudOverlay = false;
        com.example.apexclient.config.ConfigManager.save();
    }
}
