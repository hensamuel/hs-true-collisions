package dev.hs.htc.geometry;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import dev.hs.htc.geometry.MobGeometry.Point;

/** Cache exclusivamente local. Nunca recebe dados da rede nem substitui a física do servidor. */
public final class RenderedMobGeometry {
    private RenderedMobGeometry(){}
    public static final boolean ENABLED=MobHitboxes.ENABLED &&
        Boolean.parseBoolean(System.getProperty("htc.renderedMobGeometry","true"));
    private record Sample(WeakReference<Entity> owner,long time,List<AffineVolume> volumes) {}
    private static final Map<Entity,Sample> CACHE=new WeakHashMap<>();
    public static synchronized void put(Entity entity,List<AffineVolume> volumes) {
        if(!ENABLED||!entity.level().isClientSide()) return;
        if(volumes.isEmpty()) {CACHE.remove(entity);return;}
        CACHE.put(entity,new Sample(new WeakReference<>(entity),System.nanoTime(),List.copyOf(volumes)));
    }
    public static synchronized List<AffineVolume> get(Entity entity) {
        if(!ENABLED||!entity.level().isClientSide()) return List.of();
        Sample sample=CACHE.get(entity);
        if(sample==null||sample.owner().get()!=entity||System.nanoTime()-sample.time()>500_000_000L) return List.of();
        return sample.volumes();
    }
    /** O dragão mantém os alvos multipartes vanilla; seu modelo é somente diagnóstico. */
    public static List<AffineVolume> forPicking(Entity entity) {
        return entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon?List.of():get(entity);
    }
    public static Point point(Vec3 p){return new Point(p.x,p.y,p.z);}
    public static MobGeometry.Hit hit(Entity entity,List<AffineVolume> volumes,Vec3 from,Vec3 to) {
        Point anchor=point(entity.position());
        return AffineVolume.nearest(volumes,point(from).minus(anchor),point(to).minus(anchor));
    }
}
