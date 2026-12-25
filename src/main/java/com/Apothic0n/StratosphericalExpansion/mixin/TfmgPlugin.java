package com.Apothic0n.StratosphericalExpansion.mixin;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import java.util.List;
import java.util.Set;

public final class TfmgPlugin implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (mixin.endsWith(".YungCaveMixin")) return LoadingModList.get().getMods().stream().anyMatch(m -> "bettercaves".equals(m.getModId()));
        if (!mixin.contains(".mixin.Tfmg")) return true;
        return LoadingModList.get().getMods().stream().anyMatch(mod -> {
            if (!"tfmg".equals(mod.getModId())) return false;
            String version = mod.getVersion().toString();
            boolean community = "1.3.3a-community".equals(version);
            if (mixin.contains(".mixin.TfmgCe")) return community;
            if (community) return mixin.endsWith(".TfmgBedrockMixin") || mixin.endsWith(".TfmgWellMixin")
                    || mixin.endsWith(".TfmgPumpMixin");
            return "1.2.2".equals(version) && "Create: The Factory Must Grow".equals(mod.getDisplayName());
        });
    }

    @Override public void onLoad(String name) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public List<String> getMixins() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String target, ClassNode node, String name, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String name, IMixinInfo info) {}
}
