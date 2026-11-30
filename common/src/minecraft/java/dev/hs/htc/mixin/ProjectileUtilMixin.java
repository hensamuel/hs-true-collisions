package dev.hs.htc.mixin;

import dev.hs.htc.geometry.CreeperGeometry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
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
    @Unique private static final boolean HTC_CREEPER =
        Boolean.parseBoolean(System.getProperty("htc.preciseCreeper","true"));

    @Unique private static boolean htc$arrow(Entity entity) {
        if (!HTC_ARROWS) return false;
        var id=BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return id!=null && (id.toString().equals("minecraft:arrow")
            || id.toString().equals("minecraft:spectral_arrow"));
    }

    @Unique private static CreeperGeometry.Point htc$point(Vec3 p) {
        return new CreeperGeometry.Point(p.x,p.y,p.z);
    }

    @Unique private static Vec3 htc$hit(Entity entity,Vec3 from,Vec3 to) {
        if (HTC_CREEPER && entity.getClass()==Creeper.class) {
            Creeper c=(Creeper)entity;
            // A animação das pernas e a dilatação ainda não são reproduzidas.
            // Preservar a forma vanilla nesses estados evita buracos artificiais.
            if (c.isAlive() && c.getDeltaMovement().horizontalDistanceSqr()<0.0001
                    && c.getSwelling(1.0F)<=0.0F) {
                double t=CreeperGeometry.hit(htc$point(from),htc$point(to),
                    htc$point(c.position()),c.getScale(),Math.toRadians(-c.yBodyRot),
                    Math.toRadians(-c.getYHeadRot()),Math.toRadians(c.getXRot()));
                return Double.isFinite(t)?from.add(to.subtract(from).scale(t)):null;
            }
        }
        return entity.getBoundingBox().clip(from,to).orElse(null);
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
        for (Entity target:level.getEntities(source,area,matching)) {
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
        for (Entity target:level.getEntities(source,area,matching)) {
            Vec3 p=htc$hit(target,from,to);
            if (p!=null) hits.add(new EntityHitResult(target,p));
        }
        hits.sort(java.util.Comparator.comparingDouble(h->from.distanceToSqr(h.getLocation())));
        cir.setReturnValue(hits);
    }
}
