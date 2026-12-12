package dev.hs.htc.mixin.client;

import dev.hs.htc.geometry.PlantShapes;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A câmera da extração corresponde ao frame, inclusive em terceira pessoa. */
@Mixin(LevelExtractor.class)
abstract class BlockOutlineCameraMixin {
    @Inject(method="extractBlockOutline",at=@At("RETURN"),require=0)
    private void htc$outlineCamera(Camera camera,LevelRenderState state,CallbackInfo ci) {
        var outline=state.blockOutlineRenderState;
        if(outline!=null) PlantShapes.outlineViewer(outline.shape(),outline.pos(),camera.position());
    }
}
