package astraforge.flashback.compat.mixin;

import astraforge.flashback.compat.AstraForgeFFmpegProbe;
import com.moulberry.flashback.combo_options.AudioCodec;
import com.moulberry.flashback.combo_options.VideoCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.moulberry.flashback.combo_options.VideoContainer", remap = false)
public class MixinVideoContainer {

    @Inject(method = "getSupportedVideoCodecs", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void astraforge$guardSupportedVideoCodecs(boolean transparency, CallbackInfoReturnable<VideoCodec[]> cir) {
        if (!AstraForgeFFmpegProbe.isAvailable()) {
            cir.setReturnValue(new VideoCodec[0]);
        }
    }

    @Inject(method = "getSupportedAudioCodecs", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void astraforge$guardSupportedAudioCodecs(CallbackInfoReturnable<AudioCodec[]> cir) {
        if (!AstraForgeFFmpegProbe.isAvailable()) {
            cir.setReturnValue(new AudioCodec[0]);
        }
    }
}
