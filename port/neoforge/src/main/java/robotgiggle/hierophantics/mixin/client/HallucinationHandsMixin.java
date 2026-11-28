package robotgiggle.hierophantics.mixin.client;

import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import robotgiggle.hierophantics.client.HallucinationClient;

@Mixin(FirstPersonHandsAndItems.class)
abstract class HallucinationHandsMixin {
    @ModifyArg(method = "extractRenderState", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;updateForTopItem(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/ItemOwner;I)V"))
    private ItemStack hierophantics$appearance0(ItemStack original) {
        return HallucinationClient.appearance(original);
    }
}
