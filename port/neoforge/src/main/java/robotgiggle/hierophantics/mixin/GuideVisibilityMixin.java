package robotgiggle.hierophantics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import robotgiggle.hierophantics.Hierophantics;

import java.util.function.Predicate;

@Mixin(targets = "at.petrak.hexcasting.interop.modonomicon.HexGuideVisibility", remap = false)
abstract class GuideVisibilityMixin {
    @Inject(method = "flagEnabled(Ljava/lang/String;Ljava/util/function/Predicate;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void hierophantics$playerSleepFlag(String flag, Predicate<String> installed,
                                                     CallbackInfoReturnable<Boolean> result) {
        if ("hierophantics:player_sleep_spell".equals(flag)) {
            result.setReturnValue(Hierophantics.Companion.isPlayerSleepSpellEnabled());
        }
    }
}
