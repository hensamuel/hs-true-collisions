package dev.hs.htc.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hs.htc.geometry.RenderedMobGeometry;
import dev.hs.htc.geometry.client.RenderedModelCapture;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityModelCaptureMixin {
    @Shadow protected EntityModel<LivingEntityRenderState> model;
    @Unique private Matrix4f htc$base;
    @Unique private static boolean htc$failed;
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("HEAD"))
    private void htc$begin(LivingEntityRenderState state,PoseStack stack,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo ci) {
        htc$base=RenderedMobGeometry.ENABLED&&!htc$failed&&state.distanceToCameraSq<=4096?new Matrix4f(stack.last().pose()):null;
    }
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;isBodyVisible(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Z"))
    private void htc$collect(LivingEntityRenderState state,PoseStack stack,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo ci) {
        if(htc$base==null||htc$failed) return;
        try {
            // getRenderOffset já foi aplicado na pilha de entrada pelo dispatcher.
            Vec3 offset=state.passengerOffset==null?Vec3.ZERO:state.passengerOffset;
            RenderedModelCapture.capture(model,state,htc$base,stack,offset);
        } catch(RuntimeException e) {
            htc$failed=true;
            java.util.logging.Logger.getLogger("HTC").warning("Captura de modelos desativada nesta sessão: "+e);
        } finally {htc$base=null;}
    }
}
