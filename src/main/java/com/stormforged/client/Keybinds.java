package com.stormforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class Keybinds {
    public static final KeyMapping OPEN_PERKS = new KeyMapping(
            "key.stormforged.perks", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.stormforged");

    private Keybinds() {}
}
