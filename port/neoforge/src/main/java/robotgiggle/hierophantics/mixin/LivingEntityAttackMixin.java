package robotgiggle.hierophantics.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import robotgiggle.hierophantics.MindTriggers;

@Mixin(LivingEntity.class)
abstract class LivingEntityAttackMixin {
    @Inject(method = "setLastHurtMob", at = @At("TAIL"))
    private void hierophantics$triggerAttackMinds(Entity target, CallbackInfo callback) {
        if ((Object) this instanceof ServerPlayer owner && target != null) {
            MindTriggers.onAttack(owner, target);
        }
    }
}
