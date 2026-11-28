package robotgiggle.hierophantics.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import robotgiggle.hierophantics.MindTriggers;

@Mixin(Block.class)
abstract class BlockBreakMixin {
    @Inject(method = "playerDestroy", at = @At("TAIL"))
    private void hierophantics$onBreak(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state,
                                      BlockEntity blockEntity, ItemStack tool, CallbackInfo callback) {
        MindTriggers.onBreak(player, pos);
    }
}
