package com.example.lavahide;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.io.InputStream;
import java.util.List;
import java.util.Set;

/**
 * Chỉ áp dụng mixin Sodium khi hàm DefaultFluidRenderer.render() của Sodium
 * có đúng chữ ký mà mixin mong đợi. Không khớp thì bỏ qua (không crash game).
 */
public class LavaHideMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LogManager.getLogger("LavaHide");
    private static final String SODIUM_CLASS =
            "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        LOG.info("[LavaHide] shouldApplyMixin: {} -> {}", mixinClassName, targetClassName);
        if (!mixinClassName.endsWith("SodiumFluidRendererMixin")) {
            return true;
        }
        return sodiumSignatureMatches();
    }

    private boolean sodiumSignatureMatches() {
        String path = SODIUM_CLASS.replace('.', '/') + ".class";
        try (InputStream in = LavaHideMixinPlugin.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                LOG.info("[LavaHide] Không thấy Sodium, bỏ qua mixin Sodium.");
                return false;
            }
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);

            for (MethodNode m : node.methods) {
                if (!m.name.equals("render")) continue;
                LOG.info("[LavaHide] Sodium render() descriptor: {}", m.desc);

                Type[] a = Type.getArgumentTypes(m.desc);
                if (a.length != 10) continue;
                if (Type.getReturnType(m.desc).getSort() != Type.VOID) continue;
                if (!a[0].getInternalName().equals("net/caffeinemc/mods/sodium/client/world/LevelSlice")) continue;
                if (!is(a[1], "net/minecraft/class_2680", "net/minecraft/block/BlockState")) continue;
                if (!is(a[2], "net/minecraft/class_3610", "net/minecraft/fluid/FluidState")) continue;
                if (!is(a[3], "net/minecraft/class_2338", "net/minecraft/util/math/BlockPos")) continue;
                if (!is(a[4], "net/minecraft/class_2338", "net/minecraft/util/math/BlockPos")) continue;
                if (a[9].getSort() != Type.ARRAY) continue;
                if (!is(a[9].getElementType(), "net/minecraft/class_1058", "net/minecraft/client/texture/Sprite")) continue;

                LOG.info("[LavaHide] Đã khớp Sodium, bật hỗ trợ ẩn lava cho Sodium.");
                return true;
            }
            LOG.warn("[LavaHide] Chữ ký Sodium render() không khớp, mod sẽ KHÔNG ẩn được lava khi có Sodium. "
                    + "Gửi dòng '[LavaHide] Sodium render() descriptor' ở trên cho tác giả.");
        } catch (Throwable t) {
            LOG.warn("[LavaHide] Lỗi khi kiểm tra Sodium", t);
        }
        return false;
    }

    private static boolean is(Type t, String intermediary, String named) {
        String n = t.getInternalName();
        return n.equals(intermediary) || n.equals(named);
    }

    @Override public void onLoad(String mixinPackage) { LOG.info("[LavaHide] mixin plugin đã load (v1.2.0)"); }
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
