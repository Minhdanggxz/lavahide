package com.example.lavahide;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class LavaHideClient implements ClientModInitializer {
    /** true = đang ẩn lava */
    public static volatile boolean hidden = false;

    private static final Logger LOG = LogManager.getLogger("LavaHide");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private static KeyBinding toggleKey;

    /** Ghi log đúng 1 lần cho mỗi bộ vẽ (vanilla / sodium) khi nó thực sự ẩn lava. */
    public static void noteCancel(String source) {
        if (SEEN.add(source)) {
            LOG.info("[LavaHide] đã ẩn lava lần đầu qua bộ vẽ: {}", source);
        }
    }

    @Override
    public void onInitializeClient() {
        LOG.info("[LavaHide] client init v1.2.0");
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lavahide.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                "category.lavahide"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                hidden = !hidden;
                LOG.info("[LavaHide] bấm phím, hidden = {}", hidden);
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
