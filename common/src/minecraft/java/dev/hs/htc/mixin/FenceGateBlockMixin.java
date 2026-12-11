package dev.hs.htc.mixin;

import dev.hs.htc.geometry.GateGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FenceGateBlock;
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

@Mixin(FenceGateBlock.class)
abstract class FenceGateBlockMixin {
    @Unique private static final boolean HTC_GATES =
        Boolean.parseBoolean(System.getProperty("htc.preciseGates","true"));
    @Unique private static final VoxelShape[] HTC_GATE_SHAPES = htc$gateShapes();
    @Unique private static VoxelShape[] htc$gateShapes() {
        var shapes=new VoxelShape[16];
        for (int i=0;i<16;i++) {
            VoxelShape shape=Shapes.empty();
            for (var b:GateGeometry.boxes(i&3,(i&4)!=0,(i&8)!=0))
                shape=Shapes.or(shape,Shapes.box(b.minX()/16.0,b.minY()/16.0,b.minZ()/16.0,
                    b.maxX()/16.0,b.maxY()/16.0,b.maxZ()/16.0));
            shapes[i]=shape;
        }
        return shapes;
    }
    @Inject(method="getCollisionShape", at=@At("HEAD"), cancellable=true)
    private void htc$collision(BlockState state,BlockGetter level,BlockPos pos,
            CollisionContext context,CallbackInfoReturnable<VoxelShape> cir) {
        if (!HTC_GATES || state.getBlock().getClass()!=FenceGateBlock.class) return;
        var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if(id==null || !id.toString().startsWith("minecraft:")) return;
        if(state.getValue(FenceGateBlock.OPEN)) {
            cir.setReturnValue(Shapes.empty());
            return;
        }
        // Portão fechado mantém a contenção vanilla para mobs.
        if(context instanceof EntityCollisionContext entity && entity.getEntity() instanceof Player)
            htc$gate(state,level,pos,context,cir);
    }
    @Inject(method="getShape", at=@At("HEAD"), cancellable=true)
    private void htc$gate(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (!HTC_GATES || state.getBlock().getClass()!=FenceGateBlock.class) return;
        var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id==null || !id.toString().startsWith("minecraft:")) return;
        int facing=switch(state.getValue(FenceGateBlock.FACING)) {
            case SOUTH -> 0; case WEST -> 1; case NORTH -> 2; case EAST -> 3;
            default -> -1;
        };
        if(facing<0) return;
        int i=facing | (state.getValue(FenceGateBlock.IN_WALL)?4:0)
            | (state.getValue(FenceGateBlock.OPEN)?8:0);
        cir.setReturnValue(HTC_GATE_SHAPES[i]);
    }
}
