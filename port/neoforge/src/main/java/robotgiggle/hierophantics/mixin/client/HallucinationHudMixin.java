package robotgiggle.hierophantics.mixin.client;

import net.minecraft.client.gui.Hud;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import robotgiggle.hierophantics.client.HallucinationClient;

@Mixin(Hud.class)
abstract class HallucinationHudMixin {
    @ModifyArg(method = "extractSlot", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;III)V"))
    private ItemStack hierophantics$appearance0(ItemStack original) {
        return HallucinationClient.appearance(original);
    }
}
