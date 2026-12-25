package com.Apothic0n.StratosphericalExpansion.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "net.createmod.catnip.config.ConfigBase", remap = false)
public abstract class TfmgCeConfigMixin {
    // Catnip's two-int overload delegates to the bounded overload with MAX_VALUE.
    @ModifyArgs(method = "i(IILjava/lang/String;[Ljava/lang/String;)Lnet/createmod/catnip/config/ConfigBase$ConfigInt;",
            at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/config/ConfigBase;i(IIILjava/lang/String;[Ljava/lang/String;)Lnet/createmod/catnip/config/ConfigBase$ConfigInt;"))
    private void strato$range(Args args) {
        if ("com.drmangotea.tfmg.config.common.TFMGWorldGen".equals(getClass().getName())
                && "depositMaxReserves".equals(args.get(3))) {
            args.set(0, 100);
            args.set(1, 1);
            args.set(2, 100);
        }
    }
}
