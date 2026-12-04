package dev.hs.htc.mixin;

import dev.hs.htc.geometry.MobGeometry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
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

    @Unique private static final boolean HTC_MOBS =
        Boolean.parseBoolean(System.getProperty("htc.preciseMobs","true"));

    @Unique private static boolean htc$arrow(Entity entity) {
        if (!HTC_ARROWS) return false;
        var id=BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return id!=null && (id.toString().equals("minecraft:arrow")
            || id.toString().equals("minecraft:spectral_arrow"));
    }

    @Unique private static MobGeometry.Point htc$point(Vec3 p) {
        return new MobGeometry.Point(p.x,p.y,p.z);
    }

    @Unique private static MobGeometry.Model htc$model(Entity entity) {
        if (!HTC_MOBS || !(entity instanceof Mob mob) || !mob.isAlive() || mob.isBaby()
                || mob.isPassenger() || mob.getPose()!=Pose.STANDING) return null;
        var id=BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id==null) return null;
        return switch(id.toString()) {
            case "minecraft:creeper" -> HTC_CREEPER && entity instanceof Creeper c
                && c.getSwelling(1.0F)<=0.0F ? MobGeometry.Model.CREEPER : null;
            case "minecraft:zombie", "minecraft:husk" -> MobGeometry.Model.ZOMBIE;
            case "minecraft:skeleton", "minecraft:stray", "minecraft:bogged" ->
                mob.isAggressive() ? null : MobGeometry.Model.SKELETON;
            case "minecraft:pig" -> MobGeometry.Model.PIG;
            default -> null;
        };
    }

    @Unique private static Vec3 htc$hit(Entity entity,Vec3 from,Vec3 to) {
        var model=htc$model(entity);
        if(model!=null && entity instanceof Mob mob) {
            var pose=new MobGeometry.Pose(Math.toRadians(mob.yBodyRot),
                Math.toRadians(mob.getYHeadRot()),Math.toRadians(mob.getXRot()),
                mob.walkAnimation.position(),mob.walkAnimation.speed(),mob.isAggressive());
            var hit=MobGeometry.hit(model,pose,htc$point(from),htc$point(to),
                htc$point(mob.position()),mob.getScale());
            return hit==null ? null : from.add(to.subtract(from).scale(hit.fraction()));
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
}
