package dev.hs.htc.geometry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hs.htc.geometry.AffineVolume;
import dev.hs.htc.geometry.MobGeometry.Point;
import dev.hs.htc.geometry.RenderedMobGeometry;
import dev.hs.htc.mixin.client.ModelPartAccessor;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.Model;
import dev.hs.htc.geometry.ModelPartPolicy;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Extrai os cubos efetivamente visíveis da árvore animada do modelo base. */
public final class RenderedModelCapture {
    private RenderedModelCapture(){}
    private static final Map<EntityRenderState,WeakReference<Entity>> OWNERS=new WeakHashMap<>();
    private static final int MAX_VOLUMES=256;
    public static synchronized void associate(EntityRenderState state,Entity entity) {
        if(RenderedMobGeometry.ENABLED && (entity instanceof Mob || entity instanceof EnderDragon) && entity.level().isClientSide() && (!(entity instanceof net.minecraft.world.entity.monster.Creeper) || Boolean.parseBoolean(System.getProperty("htc.preciseCreeper","true"))))
            OWNERS.put(state,new WeakReference<>(entity));
    }
    private static synchronized Entity owner(EntityRenderState state) {
        var ref=OWNERS.get(state);return ref==null?null:ref.get();
    }
    public static <S extends EntityRenderState> void capture(Model<S> model,S state,
                               Matrix4f base,PoseStack actual,Vec3 renderOffset) {
        Entity entity=owner(state);
        if(entity==null||base==null) return;
        if(state.isInvisible||!entity.isAlive()) {RenderedMobGeometry.put(entity,List.of());return;}
        // Remove a transformação da câmera; conserva todas as transformações do renderer.
        Matrix4f relative=new Matrix4f(base).invert().mul(actual.last().pose());
        PoseStack local=new PoseStack();
        local.last().pose().set(relative);
        RenderedMobGeometry.put(entity,evaluate(model,state,local,RenderedMobGeometry.point(renderOffset),entity instanceof EnderDragon));
    }
    /** A mesma extração pode ser usada com uma instância de modelo independente do renderer. */
    public static <S extends EntityRenderState> List<AffineVolume> evaluate(Model<S> model,S state,
            PoseStack local,Point offset,boolean dragon) {
        model.setupAnim(state);
        var result=new ArrayList<AffineVolume>();
        visit(model.root(),local,"root",result,offset,0,dragon);
        return result.size()>=MAX_VOLUMES?List.of():List.copyOf(result);
    }
    private static Point transform(Matrix4f matrix,float x,float y,float z) {
        Vector3f v=matrix.transformPosition(new Vector3f(x/16f,y/16f,z/16f));
        return new Point(v.x,v.y,v.z);
    }
    private static void visit(ModelPart part,PoseStack stack,String path,List<AffineVolume> result,Point offset,int depth,boolean dragon) {
        if(!part.visible||depth>64||result.size()>=MAX_VOLUMES||ModelPartPolicy.decorativeHead(path)) return;
        stack.pushPose();
        try {
            part.translateAndRotate(stack);
            ModelPartAccessor data=(ModelPartAccessor)(Object)part;
            if(!part.skipDraw) {
                int index=0;
                for(var cube:data.htc$cubes()) {
                    if(result.size()>=MAX_VOLUMES) return;
                    // Usa vértices reais, inclusive deformações; min/max do Cube não inclui grow.
                    float x0=Float.POSITIVE_INFINITY,y0=x0,z0=x0,x1=Float.NEGATIVE_INFINITY,y1=x1,z1=x1;
                    for(var polygon:cube.polygons) for(var v:polygon.vertices()) {
                        x0=Math.min(x0,v.x());y0=Math.min(y0,v.y());z0=Math.min(z0,v.z());
                        x1=Math.max(x1,v.x());y1=Math.max(y1,v.y());z1=Math.max(z1,v.z());
                    }
                    // Membranas planas recebem uma espessura mínima; os recortes alfa ainda não são interpretados.
                    if(dragon && path.toLowerCase(java.util.Locale.ROOT).contains("wing")) {
                        if(x1==x0){x0-=.125f;x1+=.125f;}
                        if(y1==y0){y0-=.125f;y1+=.125f;}
                        if(z1==z0){z0-=.125f;z1+=.125f;}
                    }
                    if(!(x1>x0&&y1>y0&&z1>z0)) continue;
                    Matrix4f matrix=stack.last().pose();
                    Point o=transform(matrix,x0,y0,z0);
                    var volume=new AffineVolume(path+"#"+index++,o.plus(offset),
                        transform(matrix,x1,y0,z0).minus(o),transform(matrix,x0,y1,z0).minus(o),
                        transform(matrix,x0,y0,z1).minus(o));
                    if(volume.valid()) result.add(volume);
                }
            }
            for(var child:data.htc$children().entrySet())
                visit(child.getValue(),stack,path+"/"+child.getKey(),result,offset,depth+1,dragon);
        } finally {stack.popPose();}
    }
}
