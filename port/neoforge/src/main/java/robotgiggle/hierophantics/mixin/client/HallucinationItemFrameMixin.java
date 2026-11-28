package robotgiggle.hierophantics.mixin.client;

import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import robotgiggle.hierophantics.client.HallucinationClient;

@Mixin(ItemFrameRenderer.class)
abstract class HallucinationItemFrameMixin {
    @ModifyArg(method = "extractRenderState", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;updateForNonLiving(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/Entity;)V"))
    private ItemStack hierophantics$appearance0(ItemStack original) {
        return HallucinationClient.appearance(original);
    }
}
