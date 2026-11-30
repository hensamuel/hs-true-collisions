package dev.hs.htc.mixin;

import dev.hs.htc.geometry.GateGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FenceGateBlock.class)
abstract class FenceGateBlockMixin {
    @Unique private static final boolean HTC_GATES =
        Boolean.parseBoolean(System.getProperty("htc.preciseGates","true"));
    @Unique private static final VoxelShape[] HTC_GATE_SHAPES = htc$gateShapes();
    @Unique private static VoxelShape[] htc$gateShapes() {
        var shapes=new VoxelShape[4];
        for (int i=0;i<4;i++) {
            VoxelShape shape=Shapes.empty();
            for (var b:GateGeometry.boxes((i&1)!=0,(i&2)!=0))
                shape=Shapes.or(shape,Shapes.box(b.minX()/16.0,b.minY()/16.0,b.minZ()/16.0,
                    b.maxX()/16.0,b.maxY()/16.0,b.maxZ()/16.0));
            shapes[i]=shape;
        }
        return shapes;
    }
    @Inject(method={"getCollisionShape","getShape"}, at=@At("HEAD"), cancellable=true)
    private void htc$gate(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (!HTC_GATES || state.getBlock().getClass()!=FenceGateBlock.class
            || state.getValue(FenceGateBlock.OPEN)) return;
        var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id==null || !id.toString().startsWith("minecraft:")) return;
        int i=(state.getValue(FenceGateBlock.FACING).getAxis()==Direction.Axis.X?1:0)
            | (state.getValue(FenceGateBlock.IN_WALL)?2:0);
        cir.setReturnValue(HTC_GATE_SHAPES[i]);
    }
}
