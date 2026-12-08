package dev.hs.htc.mixin;

import dev.hs.htc.geometry.PlantShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Intercepta apenas a forma de seleção, após a implementação vanilla do bloco. */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class PlantOutlineMixin {
    @Inject(method="getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",at=@At("RETURN"),cancellable=true)
    private void htc$plantOutline(BlockGetter level,BlockPos pos,CollisionContext context,
                                  CallbackInfoReturnable<VoxelShape> cir) {
        VoxelShape previous=cir.getReturnValue();
        VoxelShape refined=PlantShapes.refine((BlockState)(Object)this,pos,previous);
        if(refined!=previous) cir.setReturnValue(refined);
    }
}
