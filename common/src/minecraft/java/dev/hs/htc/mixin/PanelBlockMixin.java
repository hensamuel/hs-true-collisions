package dev.hs.htc.mixin;

import dev.hs.htc.geometry.PanelShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({DoorBlock.class,TrapDoorBlock.class})
abstract class PanelBlockMixin {
    @Inject(method="getShape", at=@At("RETURN"), cancellable=true)
    private void htc$cutouts(BlockState state,BlockGetter level,BlockPos pos,
        CollisionContext context,CallbackInfoReturnable<VoxelShape> cir) {
        cir.setReturnValue(PanelShapes.refine(state,cir.getReturnValue()));
    }
}
