package robotgiggle.hierophantics.mixin;

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.common.recipe.BrainsweepRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import robotgiggle.hierophantics.FlayBedEntity;
import robotgiggle.hierophantics.Hierophantics;

@Mixin(targets = "at.petrak.hexcasting.common.casting.actions.spells.great.OpBrainsweep$Spell", remap = false)
public class BrainsweepSpellMixin {
    @Shadow @Final private BlockPos pos;
    @Shadow @Final private Mob sacrifice;
    @Shadow @Final private BrainsweepRecipe recipe;

    @Inject(method = "cast", at = @At("HEAD"), cancellable = true)
    private void applyImbuement(CastingEnvironment env, CallbackInfo callback) {
        if (recipe.result().is(Hierophantics.BED.get())) {
            if (!(env.getWorld().getBlockEntity(pos) instanceof FlayBedEntity bed)) {
                callback.cancel();
                return;
            }
            try {
                bed.validate(env.getWorld(), sacrifice);
            } catch (at.petrak.hexcasting.api.casting.mishaps.MishapBadBrainsweep ignored) {
                callback.cancel();
                return;
            }
            if (!bed.imbue(env.getWorld(), sacrifice, env.getPigment())) callback.cancel();
        }
    }
}
