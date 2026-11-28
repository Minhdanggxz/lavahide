package com.example.lavahide;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class LavaHideClient implements ClientModInitializer {
    /** true = đang ẩn lava */
    public static volatile boolean hidden = false;

    private static KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lavahide.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                "category.lavahide"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                hidden = !hidden;
                // build lại toàn bộ chunk để áp dụng ngay
                client.worldRenderer.reload();
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.literal("Ẩn lava: " + (hidden ? "BẬT" : "TẮT")), true);
                }
            }
        });
    }
}
