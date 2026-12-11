package dev.hs.htc.mixin;

import dev.hs.htc.geometry.PlantShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Substitui somente o raycast das formas de seleção registradas pelo HTC. */
@Mixin(VoxelShape.class)
abstract class VoxelShapeRayMixin {
    @Inject(method="clip(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/BlockHitResult;",
        at=@At("HEAD"),cancellable=true)
    private void htc$exactRay(Vec3 from,Vec3 to,BlockPos pos,CallbackInfoReturnable<BlockHitResult> cir) {
        var exact=PlantShapes.exact((VoxelShape)(Object)this);
        if(exact!=null) cir.setReturnValue(PlantShapes.clip(exact,from,to,pos));
    }
}
