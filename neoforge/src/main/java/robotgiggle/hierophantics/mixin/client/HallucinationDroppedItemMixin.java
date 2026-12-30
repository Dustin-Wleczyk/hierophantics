package robotgiggle.hierophantics.mixin.client;

import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import robotgiggle.hierophantics.client.HallucinationClient;

@Mixin(ItemEntityRenderer.class)
abstract class HallucinationDroppedItemMixin {
    @ModifyArg(method = "extractRenderState", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;extractItemGroupRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/renderer/item/ItemModelResolver;)V"))
    private ItemStack hierophantics$appearance0(ItemStack original) {
        return HallucinationClient.appearance(original);
    }
}
