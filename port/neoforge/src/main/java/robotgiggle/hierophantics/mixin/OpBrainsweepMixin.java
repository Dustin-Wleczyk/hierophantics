package robotgiggle.hierophantics.mixin;

import at.petrak.hexcasting.api.casting.castables.SpellAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBrainsweep;
import at.petrak.hexcasting.common.casting.actions.spells.great.OpBrainsweep;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import robotgiggle.hierophantics.FlayBedEntity;

import java.util.List;

@Mixin(value = OpBrainsweep.class, remap = false)
public class OpBrainsweepMixin {
    @Inject(method = "execute", at = @At("TAIL"))
    private void validateBed(List<Iota> args, CastingEnvironment env, CallbackInfoReturnable<SpellAction.Result> result,
                             @Local Mob sacrifice, @Local BlockPos pos) throws MishapBadBrainsweep {
        if (env.getWorld().getBlockEntity(pos) instanceof FlayBedEntity bed) {
            bed.validate(env.getWorld(), sacrifice);
        }
    }
}
