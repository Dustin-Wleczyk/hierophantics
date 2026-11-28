package robotgiggle.hierophantics.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import robotgiggle.hierophantics.client.HallucinationClient;

@Mixin(AbstractContainerScreen.class)
abstract class HallucinationContainerMixin {
    @ModifyArg(method = "renderSlotContents", index = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;III)V"))
    private ItemStack hierophantics$appearance0(ItemStack original) {
        return HallucinationClient.appearance(original);
    }

    @ModifyArg(method = "extractFloatingItem", index = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;II)V"))
    private ItemStack hierophantics$appearance1(ItemStack original) {
        return HallucinationClient.appearance(original);
    }
}
