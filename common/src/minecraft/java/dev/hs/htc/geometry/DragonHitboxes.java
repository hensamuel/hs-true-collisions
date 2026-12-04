package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Adaptador multipartes. Nunca modifica as caixas usadas pela IA nem o cálculo de dano. */
public final class DragonHitboxes {
    private DragonHitboxes(){}
    public static final boolean ENABLED=MobHitboxes.ENABLED &&
        Boolean.parseBoolean(System.getProperty("htc.preciseDragon","true"));
    // Registrado somente pela integração cliente. O servidor dedicado não carrega classes gráficas.
    @FunctionalInterface public interface ModelEvaluator {
        List<AffineVolume> evaluate(EnderDragon dragon);
    }
    private static volatile ModelEvaluator evaluator;
    public static void installEvaluator(ModelEvaluator value) { evaluator=value; }
    public record Snapshot(EnderDragon dragon,List<DragonCombatGeometry.Shape> shapes) {}
    private static Point point(Vec3 p){return new Point(p.x,p.y,p.z);}
    public static EnderDragon parent(Entity e) {
        if(e instanceof EnderDragonPart part) return part.parentMob;
        return e instanceof EnderDragon dragon?dragon:null;
    }
    public static Snapshot snapshot(EnderDragon dragon,boolean rendered) {
        if(!ENABLED||!dragon.isAlive()||dragon.dragonDeathTime>0||dragon.tickCount<2) return null;
        EnderDragonPart[] parts=dragon.getSubEntities();
        if(parts.length!=8) return null;
        // Ordem confirmada na versão 26.3; fallback se outro mod alterar a estrutura.
        String[] expected={"head","neck","body","tail","tail","tail","wing","wing"};
        var centers=new ArrayList<Point>(8);
        for(int i=0;i<8;i++) {
            if(!expected[i].equals(parts[i].name)) return null;
            centers.add(point(parts[i].getBoundingBox().getCenter()));
        }
        // Mira e combate usam a pose do próprio mundo, no tick atual.
        // Não usamos o cache de quadros renderizados para decidir dano.
        ModelEvaluator current=evaluator;
        if(current==null) return null;
        List<AffineVolume> model=current.evaluate(dragon);
        if(model.isEmpty()) return null;
        Point anchor=point(dragon.position());
        var shapes=new ArrayList<DragonCombatGeometry.Shape>();
        for(var v:model) {
            Point center=v.origin().plus(v.x().plus(v.y()).plus(v.z()).times(.5)).plus(anchor);
            int id=DragonCombatGeometry.associate(DragonCombatGeometry.region(v.name()),center,centers);
            shapes.add(new DragonCombatGeometry.Shape(id,new AffineVolume(v.name(),v.origin().plus(anchor),v.x(),v.y(),v.z())));
        }
        return new Snapshot(dragon,List.copyOf(shapes));
    }
    public static List<Snapshot> candidates(Level level,Entity source,AABB area,boolean rendered) {
        if(!ENABLED) return List.of();
        var result=new ArrayList<Snapshot>();
        // As asas e a cauda podem estar fora da AABB principal.
        for(EnderDragon dragon:level.getEntitiesOfClass(EnderDragon.class,area.inflate(24),d->d.isAlive()&&d!=parent(source))) {
            Snapshot snapshot=snapshot(dragon,rendered);
            if(snapshot!=null) result.add(snapshot);
        }
        return result;
    }
    public static boolean replaces(Entity entity,List<Snapshot> snapshots) {
        EnderDragon dragon=parent(entity);
        if(dragon==null) return false;
        for(Snapshot s:snapshots) if(s.dragon()==dragon) return true;
        return false;
    }
    public static EntityHitResult hit(Snapshot snapshot,Vec3 from,Vec3 to,Predicate<Entity> matching,boolean includeInside) {
        EnderDragonPart[] parts=snapshot.dragon().getSubEntities();
        var hit=DragonCombatGeometry.nearest(snapshot.shapes(),point(from),point(to),includeInside,
            i->i>=0&&i<parts.length&&!parts[i].isRemoved()&&matching.test(parts[i]));
        if(hit==null) return null;
        return new EntityHitResult(parts[hit.part()],from.add(to.subtract(from).scale(hit.fraction())));
    }
}
