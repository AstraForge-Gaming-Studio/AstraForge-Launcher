package astraforge.flashback.compat.mixin;

import astraforge.flashback.compat.AstraForgeFFmpegProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.moulberry.flashback.combo_options.AudioCodec", remap = false)
public class MixinAudioCodec {

    @Inject(method = "getEncoders", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void astraforge$guardAudioEncoders(CallbackInfoReturnable<String[]> cir) {
        if (!AstraForgeFFmpegProbe.isAvailable()) {
            cir.setReturnValue(new String[0]);
        }
    }
}
