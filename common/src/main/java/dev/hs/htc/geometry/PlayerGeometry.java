package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.Part;
import dev.hs.htc.geometry.MobGeometry.Point;
import dev.hs.htc.geometry.MobGeometry.Pose;
import java.util.ArrayList;
import java.util.List;

/** Perfil independente do cliente. Pixels do modelo, Y para cima e frente +Z.
 * Não inclui roupa, itens, capas ou armadura. Não reproduz todas as animações vanilla.
 */
public final class PlayerGeometry {
    private PlayerGeometry(){}
    public static final double MODEL_SCALE=0.9375;
    private static Part part(String name,double x,double y,double z,
            double x0,double y0,double z0,double x1,double y1,double z1,double yaw,double pitch) {
        return new Part(name,new Point(x,y,z),new Point(x0,y0,z0),new Point(x1,y1,z1),yaw,pitch);
    }
    public static List<Part> parts(Pose pose,boolean slim,boolean crouching) {
        double stride=Math.cos(pose.phase()*0.6662)*Math.max(0,Math.min(1,pose.speed()));
        double headYaw=pose.headYaw()-pose.bodyYaw();
        double headY=crouching?19.8:24;
        double bodyY=crouching?20.8:24;
        double armY=crouching?18.8:22;
        double legZ=crouching?-4:0;
        double width=slim?3:4;
        var parts=new ArrayList<Part>(6);
        parts.add(part("cabeca",0,headY,0,-4,0,-4,4,8,4,headYaw,pose.headPitch()));
        parts.add(part("tronco",0,bodyY,0,-4,-12,-2,4,0,2,0,crouching?.5:0));
        for(int side:new int[]{-1,1}) {
            // Right arm at negative X, left at positive X. Slim narrows only
            // the exterior of the arm, not the shoulder joint.
            parts.add(part(side<0?"braco_direito":"braco_esquerdo",side*5,armY,0,
                side<0?1-width:-1,-10,-2,side<0?1:width-1,2,2,0,
                side*stride+(crouching?.4:0)));
            parts.add(part(side<0?"perna_direita":"perna_esquerda",side*1.9,12,legZ,
                -2,-12,-2,2,0,2,0,-side*stride*1.4));
        }
        return List.copyOf(parts);
    }
}
