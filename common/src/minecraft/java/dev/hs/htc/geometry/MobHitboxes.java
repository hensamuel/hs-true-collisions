package dev.hs.htc.geometry;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

/** Snapshot compartilhado entre mira, projéteis, ataques de raio e depuração. */
public final class MobHitboxes {
    private MobHitboxes() {}
    public static final boolean ENABLED=Boolean.parseBoolean(System.getProperty("htc.preciseMobs","true"));
    private static final boolean HTC_MOBS=ENABLED;
    private static final boolean HTC_CREEPER=Boolean.parseBoolean(System.getProperty("htc.preciseCreeper","true"));
    private static MobGeometry.Model model(Entity entity) {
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
            case "minecraft:cow", "minecraft:mooshroom" -> MobGeometry.Model.COW;
            case "minecraft:sheep" -> MobGeometry.Model.SHEEP;
            case "minecraft:chicken" -> mob.onGround()?MobGeometry.Model.CHICKEN:null;
            case "minecraft:enderman" -> mob.isAggressive()?null:MobGeometry.Model.ENDERMAN;
            default -> null;
        };
    }


    public record Snapshot(MobGeometry.Pose pose,MobGeometry.Point feet,double scale,List<MobGeometry.Part> parts) {
        public MobGeometry.Hit hit(Vec3 from,Vec3 to) {
            return MobGeometry.hitParts(parts,pose,point(from),point(to),feet,scale);
        }
        public Vec3 intersection(Vec3 from,Vec3 to) {
            var h=hit(from,to);
            return h==null?null:from.add(to.subtract(from).scale(h.fraction()));
        }
    }
    private static MobGeometry.Point point(Vec3 p) {return new MobGeometry.Point(p.x,p.y,p.z);}
    public static Snapshot snapshot(Entity entity) {
        if(entity instanceof net.minecraft.world.entity.player.Player player) return PlayerHitboxes.snapshot(player);
        var model=model(entity);
        if(model==null || !(entity instanceof Mob mob)) return null;
        double scale=mob.getScale();
        if(!(scale>0)||!Double.isFinite(scale)) return null;
        var pose=new MobGeometry.Pose(Math.toRadians(mob.yBodyRot),Math.toRadians(mob.getYHeadRot()),
            Math.toRadians(mob.getXRot()),mob.walkAnimation.position(),mob.walkAnimation.speed(),mob.isAggressive());
        return new Snapshot(pose,point(mob.position()),scale,MobGeometry.parts(model,pose));
    }
}
