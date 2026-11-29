package com.example.lavahide;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class LavaHideClient implements ClientModInitializer {
    /** true = đang ẩn lava */
    public static volatile boolean hidden = false;

    /** true = đang hiện khung lava nguồn (độc lập với việc ẩn lava) */
    public static volatile boolean framesOn = false;

    /** Danh sách khung: mỗi phần tử {x, yMặtTrên, z} của 1 block lava nguồn. */
    private static volatile List<double[]> frames = List.of();

    // Phạm vi quét khung quanh người chơi (chỉnh ở đây nếu thấy lag hoặc muốn xa hơn)
    private static final int RADIUS_XZ = 16;
    private static final int RADIUS_Y = 10;
    private static final int MAX_FRAMES = 1500;
    private static final int SCAN_INTERVAL_TICKS = 20;

    private static final Logger LOG = LogManager.getLogger("LavaHide");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private static KeyBinding toggleKey;
    private static KeyBinding frameKey;
    private static int scanTimer = 0;

    public static List<double[]> frames() {
        return frames;
    }

    /** Ghi log đúng 1 lần cho mỗi bộ vẽ (vanilla / sodium) khi nó thực sự ẩn lava. */
    public static void noteCancel(String source) {
        if (SEEN.add(source)) {
            LOG.info("[LavaHide] đã ẩn lava lần đầu qua bộ vẽ: {}", source);
        }
    }

    @Override
    public void onInitializeClient() {
        LOG.info("[LavaHide] client init v1.4.0");

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lavahide.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                "category.lavahide"
        ));

        frameKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lavahide.frames",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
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

            while (frameKey.wasPressed()) {
                framesOn = !framesOn;
                LOG.info("[LavaHide] bấm phím khung, framesOn = {}", framesOn);
                if (!framesOn) {
                    frames = List.of();
                }
                scanTimer = SCAN_INTERVAL_TICKS; // quét ngay ở tick kế tiếp
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.literal("Khung lava: " + (framesOn ? "BẬT" : "TẮT")), true);
                }
            }

            if (framesOn && client.world != null && client.player != null) {
                if (++scanTimer >= SCAN_INTERVAL_TICKS) {
                    scanTimer = 0;
                    frames = scan(client);
                }
            } else if (!frames.isEmpty()) {
                frames = List.of();
            }
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(LavaFrameRenderer::render);
    }

    /** Tìm các block lava nguồn ở lớp trên cùng (phía trên không còn lava) quanh người chơi. */
    private static List<double[]> scan(MinecraftClient client) {
        ClientWorld world = client.world;
        BlockPos c = client.player.getBlockPos();
        List<double[]> out = new ArrayList<>();
        BlockPos.Mutable p = new BlockPos.Mutable();
        BlockPos.Mutable up = new BlockPos.Mutable();

        for (int dx = -RADIUS_XZ; dx <= RADIUS_XZ; dx++) {
            for (int dz = -RADIUS_XZ; dz <= RADIUS_XZ; dz++) {
                for (int dy = -RADIUS_Y; dy <= RADIUS_Y; dy++) {
                    p.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    FluidState fs = world.getFluidState(p);
                    if (!fs.isIn(FluidTags.LAVA) || !fs.isStill()) continue;

                    up.set(p.getX(), p.getY() + 1, p.getZ());
                    if (world.getFluidState(up).isIn(FluidTags.LAVA)) continue;

                    out.add(new double[]{p.getX(), p.getY() + fs.getHeight(world, p), p.getZ()});
                    if (out.size() >= MAX_FRAMES) return out;
                }
            }
        }
        return out;
    }
}
