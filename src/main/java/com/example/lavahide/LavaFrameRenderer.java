package com.example.lavahide;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.List;

/** Vẽ khung vuông trong suốt (viền + nền mờ) trên mặt trên của lava nguồn khi bật khung (xuyên tường). */
public final class LavaFrameRenderer {
    private static final float R = 1.0f, G = 0.45f, B = 0.0f;   // màu cam lava
    private static final float FILL_ALPHA = 0.22f;
    private static final float LINE_ALPHA = 1.0f;
    private static final float LIFT = 0.01f;                    // nâng nhẹ để khỏi bị z-fighting

    private LavaFrameRenderer() {}

    public static void render(WorldRenderContext ctx) {
        if (!LavaHideClient.framesOn) return;
        List<double[]> list = LavaHideClient.frames();
        if (list.isEmpty()) return;

        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Vec3d cam = ctx.camera().getPos();
        Matrix4f m = ms.peek().getPositionMatrix();
        Tessellator t = Tessellator.getInstance();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest(); // vẽ xuyên tường
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        // Nền mờ
        BufferBuilder fill = t.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (double[] f : list) {
            float x0 = (float) (f[0] - cam.x);
            float y = (float) (f[1] - cam.y) + LIFT;
            float z0 = (float) (f[2] - cam.z);
            float x1 = x0 + 1f, z1 = z0 + 1f;
            fill.vertex(m, x0, y, z0).color(R, G, B, FILL_ALPHA);
            fill.vertex(m, x0, y, z1).color(R, G, B, FILL_ALPHA);
            fill.vertex(m, x1, y, z1).color(R, G, B, FILL_ALPHA);
            fill.vertex(m, x1, y, z0).color(R, G, B, FILL_ALPHA);
        }
        BufferRenderer.drawWithGlobalProgram(fill.end());

        // Viền khung
        RenderSystem.lineWidth(2.0f);
        BufferBuilder lines = t.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (double[] f : list) {
            float x0 = (float) (f[0] - cam.x);
            float y = (float) (f[1] - cam.y) + LIFT;
            float z0 = (float) (f[2] - cam.z);
            float x1 = x0 + 1f, z1 = z0 + 1f;
            line(lines, m, x0, y, z0, x1, y, z0);
            line(lines, m, x1, y, z0, x1, y, z1);
            line(lines, m, x1, y, z1, x0, y, z1);
            line(lines, m, x0, y, z1, x0, y, z0);
        }
        BufferRenderer.drawWithGlobalProgram(lines.end());

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void line(BufferBuilder b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1) {
        b.vertex(m, x0, y0, z0).color(R, G, B, LINE_ALPHA);
        b.vertex(m, x1, y1, z1).color(R, G, B, LINE_ALPHA);
    }
}
