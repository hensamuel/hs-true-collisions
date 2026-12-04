package dev.hs.htc.mixin.client;

import dev.hs.htc.geometry.client.RenderedModelCapture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
abstract class EntityRendererStateMixin {
    @Inject(method="createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
        at=@At("RETURN"))
    private void htc$identify(Entity entity,float partialTicks,CallbackInfoReturnable<EntityRenderState> cir) {
        RenderedModelCapture.associate(cir.getReturnValue(),entity);
    }
}
