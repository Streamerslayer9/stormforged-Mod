package com.stormforged.client;

import net.minecraft.client.Minecraft;

/** Client-only entry points that common code reaches through DistExecutor. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openPerkScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setScreen(new PerkScreen());
        }
    }
}
