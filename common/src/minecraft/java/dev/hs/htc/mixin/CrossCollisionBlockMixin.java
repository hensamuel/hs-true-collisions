package dev.hs.htc.mixin;

import dev.hs.htc.geometry.FenceGeometry;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrossCollisionBlock.class)
abstract class CrossCollisionBlockMixin {
    @Unique private static final boolean HTC_ENABLED =
        Boolean.parseBoolean(System.getProperty("htc.preciseFences", "true"));
    @Unique private static final Set<String> HTC_FENCES = Set.of(
        "minecraft:oak_fence", "minecraft:spruce_fence", "minecraft:birch_fence",
        "minecraft:jungle_fence", "minecraft:acacia_fence", "minecraft:dark_oak_fence",
        "minecraft:mangrove_fence", "minecraft:cherry_fence", "minecraft:bamboo_fence",
        "minecraft:pale_oak_fence", "minecraft:crimson_fence", "minecraft:warped_fence");
    @Unique private static final VoxelShape[] HTC_SHAPES = htc$createShapes();

    @Unique private static VoxelShape[] htc$createShapes() {
        VoxelShape[] shapes = new VoxelShape[16];
        for (int mask = 0; mask < shapes.length; mask++) {
            VoxelShape shape = Shapes.empty();
            for (var b : FenceGeometry.boxes(mask)) {
                shape = Shapes.or(shape, Shapes.box(b.minX()/16.0,b.minY()/16.0,b.minZ()/16.0,
                    b.maxX()/16.0,b.maxY()/16.0,b.maxZ()/16.0));
            }
            shapes[mask] = shape;
        }
        return shapes;
    }

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void htc$playerCollision(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        // Contexto vazio (cache/pathfinding), mobs, montarias: altura vanilla.
        if(context instanceof EntityCollisionContext entity && entity.getEntity() instanceof Player)
            htc$preciseFence(state,level,pos,context,cir);
    }

    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true)
    private void htc$preciseFence(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (!HTC_ENABLED || state.getBlock().getClass() != FenceBlock.class) return;
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id == null || !HTC_FENCES.contains(id.toString())) return;
        int mask = (state.getValue(CrossCollisionBlock.NORTH) ? FenceGeometry.NORTH : 0)
            | (state.getValue(CrossCollisionBlock.EAST) ? FenceGeometry.EAST : 0)
            | (state.getValue(CrossCollisionBlock.SOUTH) ? FenceGeometry.SOUTH : 0)
            | (state.getValue(CrossCollisionBlock.WEST) ? FenceGeometry.WEST : 0);
        cir.setReturnValue(HTC_SHAPES[mask]);
    }
}
