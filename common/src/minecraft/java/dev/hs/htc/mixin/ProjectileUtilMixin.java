package dev.hs.htc.mixin;

import dev.hs.htc.geometry.MobHitboxes;
import dev.hs.htc.geometry.RenderedMobGeometry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectileUtil.class)
abstract class ProjectileUtilMixin {
    @Unique private static final boolean HTC_ARROWS =
        Boolean.parseBoolean(System.getProperty("htc.preciseArrows","true"));
    @Unique private static boolean htc$arrow(Entity entity) {
        if (!HTC_ARROWS) return false;
        var id=BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return id!=null && (id.toString().equals("minecraft:arrow")
            || id.toString().equals("minecraft:spectral_arrow"));
    }

    @Unique private static Vec3 htc$hit(Entity entity,Vec3 from,Vec3 to) {
        var snapshot=MobHitboxes.snapshot(entity);
        return snapshot==null?entity.getBoundingBox().clip(from,to).orElse(null):snapshot.intersection(from,to);
    }

    // Mira: respeita o segmento limitado pelo bloco e o alcance original.
    @Inject(method="getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
        at=@At("HEAD"),cancellable=true)
    private static void htc$pick(Entity source,Vec3 from,Vec3 to,AABB area,
            Predicate<Entity> matching,double maxDistanceSquared,CallbackInfoReturnable<EntityHitResult> cir) {
        if(!MobHitboxes.ENABLED) return;
        var targets=source.level().getEntities(source,area.inflate(1.5),matching);
        if(targets.stream().noneMatch(e->!RenderedMobGeometry.forPicking(e).isEmpty()||MobHitboxes.snapshot(e)!=null)) return;
        EntityHitResult best=null;
        double nearest=maxDistanceSquared;
        for(Entity target:targets) {
            var rendered=RenderedMobGeometry.forPicking(target);
            var snapshot=rendered.isEmpty()?MobHitboxes.snapshot(target):null;
            Vec3 p;
            boolean inside;
            if(!rendered.isEmpty()||snapshot!=null) {
                var hit=rendered.isEmpty()?snapshot.hit(from,to):RenderedMobGeometry.hit(target,rendered,from,to);
                if(hit==null) continue;
                inside=hit.fraction()==0;
                p=from.add(to.subtract(from).scale(hit.fraction()));
            } else {
                if(!target.getBoundingBox().intersects(area)) continue;
                var bounds=target.getBoundingBox().inflate(target.getPickRadius());
                inside=bounds.contains(from);
                p=bounds.clip(from,to).orElse(inside?from:null);
                if(p==null) continue;
            }
            if(inside) {
                if(nearest>=0 && target.canBePickedFromInside()) {
                    best=new EntityHitResult(target,p);
                    nearest=0;
                }
                continue;
            }
            double distance=from.distanceToSqr(p);
            if(distance>maxDistanceSquared || (distance>=nearest && nearest!=0)) continue;
            if(target.getRootVehicle()==source.getRootVehicle()) {
                if(nearest==0) best=new EntityHitResult(target,p);
            } else {
                best=new EntityHitResult(target,p);
                nearest=distance;
            }
        }
        cir.setReturnValue(best);
    }

    // Assinaturas específicas do 26.3; os demais tipos de projétil mantêm o fluxo original.
    @Inject(method="getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
        at=@At("HEAD"),cancellable=true)
    private static void htc$nearest(Level level,Entity source,Vec3 from,Vec3 to,
            AABB area,Predicate<Entity> matching,float margin,
            CallbackInfoReturnable<EntityHitResult> cir) {
        if (!htc$arrow(source)) return;
        EntityHitResult nearest=null;
        double best=Double.POSITIVE_INFINITY;
        for (Entity target:level.getEntities(source,area.inflate(0.5),matching)) {
            Vec3 p=htc$hit(target,from,to);
            if (p==null) continue;
            double distance=from.distanceToSqr(p);
            if (distance<best) {
                nearest=new EntityHitResult(target,p);
                best=distance;
            }
        }
        cir.setReturnValue(nearest);
    }

    @Inject(method="getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;",
        at=@At("HEAD"),cancellable=true)
    private static void htc$piercing(Level level,Entity source,Vec3 from,Vec3 to,
            AABB area,Predicate<Entity> matching,float margin,ClipContext.Block clipType,
            boolean includeFromEntity,boolean projectSurface,
            CallbackInfoReturnable<Collection<EntityHitResult>> cir) {
        if (!htc$arrow(source) || includeFromEntity || projectSurface) return;
        var hits=new ArrayList<EntityHitResult>();
        for (Entity target:level.getEntities(source,area.inflate(0.5),matching)) {
            Vec3 p=htc$hit(target,from,to);
            if (p!=null) hits.add(new EntityHitResult(target,p));
        }
        hits.sort(java.util.Comparator.comparingDouble(h->from.distanceToSqr(h.getLocation())));
        cir.setReturnValue(hits);
    }
    // Para ataques com alcance/raycast vanilla e flechas em modos especiais,
    // mantém resultados vanilla dos demais alvos e substitui apenas os volumes suportados.
    @Inject(method="getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;", at=@At("RETURN"),cancellable=true)
    private static void htc$attackVolumes(Level level,Entity source,Vec3 from,Vec3 to,AABB area,
            Predicate<Entity> matching,float margin,ClipContext.Block clipType,
            boolean includeFromEntity,boolean projectSurface,
            CallbackInfoReturnable<Collection<EntityHitResult>> cir) {
        if(!MobHitboxes.ENABLED || (!(source instanceof Player) && !htc$arrow(source))) return;
        if(htc$arrow(source) && !includeFromEntity && !projectSurface) return;
        var targets=level.getEntities(source,area.inflate(0.5),matching);
        var snapshots=new java.util.HashMap<Entity,MobHitboxes.Snapshot>();
        for(Entity target:targets) {
            var snapshot=MobHitboxes.snapshot(target);
            if(snapshot!=null) snapshots.put(target,snapshot);
        }
        if(snapshots.isEmpty()) return;
        var hits=new ArrayList<EntityHitResult>();
        for(var hit:cir.getReturnValue()) if(!snapshots.containsKey(hit.getEntity())) hits.add(hit);
        for(var entry:snapshots.entrySet()) {
            var hit=entry.getValue().hit(from,to);
            if(hit==null || (!includeFromEntity && hit.fraction()==0)) continue;
            hits.add(new EntityHitResult(entry.getKey(),from.add(to.subtract(from).scale(hit.fraction()))));
        }
        hits.sort(java.util.Comparator.comparingDouble(h->from.distanceToSqr(h.getLocation())));
        cir.setReturnValue(hits);
    }
}
