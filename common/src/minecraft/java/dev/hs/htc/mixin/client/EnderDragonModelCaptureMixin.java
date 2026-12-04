package dev.hs.htc.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hs.htc.geometry.RenderedMobGeometry;
import dev.hs.htc.geometry.DragonHitboxes;
import dev.hs.htc.geometry.client.IntegratedDragonEvaluator;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import dev.hs.htc.geometry.client.RenderedModelCapture;
import net.minecraft.client.model.monster.dragon.EnderDragonModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Renderizador especial: captura após as transformações de voo, antes do envio do modelo. */
@Mixin(EnderDragonRenderer.class)
abstract class EnderDragonModelCaptureMixin {
    @Shadow @Final private EnderDragonModel model;
    @Inject(method="<init>",at=@At("RETURN"))
    private void htc$installEvaluator(EntityRendererProvider.Context context,CallbackInfo ci) {
        if(!DragonHitboxes.ENABLED) return;
        try {
            DragonHitboxes.installEvaluator(new IntegratedDragonEvaluator());
        } catch(RuntimeException | LinkageError e) {
            DragonHitboxes.installEvaluator(null);
            java.util.logging.Logger.getLogger("HTC").warning("HTC: não foi possível criar modelo de combate independente: "+e);
        }
    }
    @Unique private Matrix4f htc$base;
    @Unique private boolean htc$failed;
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("HEAD"))
    private void htc$begin(EnderDragonRenderState state,PoseStack stack,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo ci) {
        htc$base=RenderedMobGeometry.ENABLED&&!htc$failed?new Matrix4f(stack.last().pose()):null;
    }
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/texture/OverlayTexture;pack(FZ)I"),require=0)
    private void htc$collect(EnderDragonRenderState state,PoseStack stack,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo ci) {
        if(htc$base==null||htc$failed) return;
        try {
            RenderedModelCapture.capture(model,state,htc$base,stack,Vec3.ZERO);
        } catch(RuntimeException e) {
            htc$failed=true;
            java.util.logging.Logger.getLogger("HTC").warning("Captura do dragão desativada: "+e);
        } finally {htc$base=null;}
    }
}
