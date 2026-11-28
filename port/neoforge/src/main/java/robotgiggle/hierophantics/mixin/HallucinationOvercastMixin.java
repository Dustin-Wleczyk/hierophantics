package robotgiggle.hierophantics.mixin;

import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import robotgiggle.hierophantics.Hallucinations;

@Mixin(value = PlayerBasedCastEnv.class, remap = false)
abstract class HallucinationOvercastMixin {
    @Shadow @Final protected ServerPlayer caster;

    @Inject(method = "extractMediaFromInventory", at = @At(value = "INVOKE",
        target = "Lat/petrak/hexcasting/api/casting/mishaps/Mishap;trulyHurt(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void hierophantics$overcast(long cost, boolean allowOvercast, boolean simulate,
                                       CallbackInfoReturnable<Long> callback) {
        Hallucinations.overcast(caster);
    }
}
