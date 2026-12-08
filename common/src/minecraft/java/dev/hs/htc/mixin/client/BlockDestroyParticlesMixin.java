package dev.hs.htc.mixin.client;

import dev.hs.htc.geometry.PlantShapes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Conserva o efeito vanilla de quebra, independente da quantidade de volumes de seleção. */
@Mixin(ClientLevel.class)
abstract class BlockDestroyParticlesMixin {
    @Redirect(method="addDestroyBlockEffect",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/block/state/BlockState;getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"),require=0)
    private VoxelShape htc$originalShape(BlockState state,BlockGetter level,BlockPos pos) {
        return PlantShapes.vanillaOutline(()->state.getShape(level,pos));
    }
    // Alguns compiladores/patches de loader referenciam a classe que declara o método.
    @Redirect(method="addDestroyBlockEffect",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase;getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"),require=0)
    private VoxelShape htc$baseShape(BlockBehaviour.BlockStateBase state,BlockGetter level,BlockPos pos) {
        return PlantShapes.vanillaOutline(()->state.getShape(level,pos));
    }
}
