package dev.hs.htc.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WallBlock.class)
abstract class WallBlockMixin {
    @Unique private static final boolean HTC_WALLS =
        Boolean.parseBoolean(System.getProperty("htc.preciseWalls","true"));

    @Shadow protected abstract VoxelShape getShape(BlockState state, BlockGetter level,
        BlockPos pos, CollisionContext context);

    @Inject(method="getCollisionShape", at=@At("HEAD"), cancellable=true)
    private void htc$wall(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (!HTC_WALLS || state.getBlock().getClass()!=WallBlock.class ||
            !(context instanceof EntityCollisionContext entity && entity.getEntity() instanceof Player)) return;
        var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id!=null && id.toString().startsWith("minecraft:"))
            cir.setReturnValue(getShape(state,level,pos,context));
    }
}
