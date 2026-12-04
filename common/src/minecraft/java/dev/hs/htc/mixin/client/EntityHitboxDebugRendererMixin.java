package dev.hs.htc.mixin.client;

import dev.hs.htc.geometry.MobHitboxes;
import dev.hs.htc.geometry.DragonHitboxes;
import dev.hs.htc.geometry.RenderedMobGeometry;
import dev.hs.htc.geometry.MobGeometry;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Diagnóstico do dragão separado do contorno genérico de entidades. */
@Mixin(EntityHitboxDebugRenderer.class)
abstract class EntityHitboxDebugRendererMixin {
    // Desenha a geometria consultada pelo raycast no mundo cliente local.
    // Se não houver avaliação válida, NÃO cancela o diagnóstico original.
    @Inject(method="showHitboxes",at=@At("HEAD"),cancellable=true)
    private void htc$dragonCombatDebug(Entity entity,float partialTicks,boolean server,CallbackInfo ci) {
        if(server || !(entity instanceof EnderDragon dragon)
            || Boolean.getBoolean("htc.debugDragonVanilla")) return;
        var combat=DragonHitboxes.snapshot(dragon,false);
        if(combat==null || combat.shapes().isEmpty()) return;
        var zero=new MobGeometry.Point(0,0,0);
        for(var shape:combat.shapes())
            htc$edges(shape.volume().corners(zero),Vec3.ZERO,0xff00ffff);
        if(Boolean.getBoolean("htc.debugDragonRendered")) {
            var anchor=RenderedMobGeometry.point(entity.getPosition(partialTicks));
            for(var volume:RenderedMobGeometry.get(entity))
                htc$edges(volume.corners(anchor),Vec3.ZERO,0xffffaa00);
        }
        // O plano de olhos, as oito caixas e a seta vanilla não representam
        // os volumes do HTC. Cancela APENAS o desenho, nunca a física.
        ci.cancel();
    }

    @Redirect(method="showHitboxes",at=@At(value="INVOKE",
        target="Lnet/minecraft/gizmos/Gizmos;cuboid(Lnet/minecraft/world/phys/AABB;Lnet/minecraft/gizmos/GizmoStyle;)Lnet/minecraft/gizmos/GizmoProperties;",ordinal=0))
    private GizmoProperties htc$drawParts(AABB vanilla,GizmoStyle style,Entity entity,float partialTicks,boolean server) {
        var rendered=server?java.util.List.<dev.hs.htc.geometry.AffineVolume>of():RenderedMobGeometry.get(entity);
        if(!rendered.isEmpty()) {
            var anchor=RenderedMobGeometry.point(entity.getPosition(partialTicks));
            GizmoProperties last=null;
            // Ciano identifica o modelo interpolado; combate local avalia a mesma animação por tick.
            int modelColor=entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon?0xff00ffff:0xffffffff;
            for(var volume:rendered) last=htc$edges(volume.corners(anchor),Vec3.ZERO,modelColor);
            if(entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon
                && Boolean.parseBoolean(System.getProperty("htc.debugDragonCombat","false"))) {
                var combat=DragonHitboxes.snapshot(dragon,false);
                if(combat!=null) for(var part:combat.shapes())
                    htc$edges(part.volume().corners(new MobGeometry.Point(0,0,0)),Vec3.ZERO,0xffffaa00);
            }
            return last==null?Gizmos.cuboid(vanilla,style):last;
        }
        var snapshot=MobHitboxes.snapshot(entity);
        if(snapshot==null) return Gizmos.cuboid(vanilla,style);
        var offset=entity.getPosition(partialTicks).subtract(entity.position());
        int color=server?0xff00ff00:0xffffffff;
        GizmoProperties last=null;
        for(var part:snapshot.parts()) {
            var corners=part.corners(snapshot.pose(),snapshot.feet(),snapshot.scale());
            last=htc$edges(corners,offset,color);
        }
        return last==null?Gizmos.cuboid(vanilla,style):last;
    }
    @org.spongepowered.asm.mixin.Unique
    private static GizmoProperties htc$edges(java.util.List<MobGeometry.Point> corners,Vec3 offset,int color) {
        GizmoProperties last=null;
        for(int i=0;i<8;i++) for(int bit:new int[]{1,2,4}) {
            if((i&bit)!=0) continue;
            var a=corners.get(i);var b=corners.get(i|bit);
            last=Gizmos.line(new Vec3(a.x(),a.y(),a.z()).add(offset),
                new Vec3(b.x(),b.y(),b.z()).add(offset),color);
        }
        return last;
    }
}
