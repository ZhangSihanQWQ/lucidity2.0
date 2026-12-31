package ml.mypals.lucidity;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class LucidityMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        FabricLoader loader = FabricLoader.getInstance();
        if (mixinClassName.contains(".compat.litematicaMap.")) {
            String map = mixinClassName.endsWith(".GuiMapMixin") ? "xaeroworldmap" : "xaerominimap";
            return loader.isModLoaded("litematica") && loader.isModLoaded(map);
        }
        if (targetClassName.startsWith("net.caffeinemc.mods.sodium.")) return loader.isModLoaded("sodium");
        if (targetClassName.startsWith("net.raphimc.immediatelyfast.")) return loader.isModLoaded("immediatelyfast");
        if (targetClassName.startsWith("dev.tr7zw.entityculling.")) {
            // Check each provider without loading it before Mixin can transform it.
            return loader.getModContainer("entityculling")
                    .flatMap(mod -> mod.findPath(targetClassName.replace('.', '/') + ".class"))
                    .isPresent();
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
