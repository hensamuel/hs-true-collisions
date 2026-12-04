package dev.hs.htc.mixin.client;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import dev.hs.htc.geometry.client.PanelModelOverrides;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ModelManager.class)
abstract class PanelModelManagerMixin {
    @Inject(method="loadBlockModels",at=@At("RETURN"),cancellable=true)
    private static void htc$loadPanels(ResourceManager resources,Executor executor,
        CallbackInfoReturnable<CompletableFuture<Map<Identifier,UnbakedModel>>> cir) {
        cir.setReturnValue(cir.getReturnValue().thenApplyAsync(
            models->PanelModelOverrides.apply(models,resources),executor));
    }
}
