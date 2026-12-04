package dev.hs.htc.geometry;

import java.util.ArrayList;
import java.util.List;

/** Núcleo de hitboxes articuladas. Coordenadas em pixels, eixo Y para cima,
 *  frente +Z. Nenhuma dependência de renderização ou do Minecraft.
 */
public final class MobGeometry {
    private MobGeometry() {}
    public enum Model { CREEPER, ZOMBIE, SKELETON, PIG, COW, SHEEP, CHICKEN, ENDERMAN }
    public record Point(double x,double y,double z) {
        public Point plus(Point p){return new Point(x+p.x,y+p.y,z+p.z);}
        public Point minus(Point p){return new Point(x-p.x,y-p.y,z-p.z);}
        public Point times(double s){return new Point(x*s,y*s,z*s);}
        public Point yaw(double a){double c=Math.cos(a),s=Math.sin(a);return new Point(c*x-s*z,y,s*x+c*z);}
        public Point pitch(double a){double c=Math.cos(a),s=Math.sin(a);return new Point(x,c*y-s*z,s*y+c*z);}
    }
    public record Pose(double bodyYaw,double headYaw,double headPitch,double phase,
                       double speed,boolean aggressive) {}
    /** Volume local ao pivô: yaw global relativo ao corpo, pitch local. */
    public record Part(String name,Point pivot,Point min,Point max,double yaw,double pitch) {
        /** Oito vértices no mundo, na mesma transformação inversa usada pelo raycast. */
        public List<Point> corners(Pose pose,Point feet,double scale) {
            var corners=new ArrayList<Point>(8);
            for(int i=0;i<8;i++) {
                Point local=new Point((i&1)==0?min.x:max.x,(i&2)==0?min.y:max.y,(i&4)==0?min.z:max.z);
                corners.add(local.pitch(pitch).yaw(yaw).plus(pivot).yaw(pose.bodyYaw)
                    .times(scale/16).plus(feet));
            }
            return List.copyOf(corners);
        }
        public double intersect(Point from,Point to) {
            Point a=from.minus(pivot).yaw(-yaw).pitch(-pitch);
            Point b=to.minus(pivot).yaw(-yaw).pitch(-pitch);
            double[] p={a.x,a.y,a.z},d={b.x-a.x,b.y-a.y,b.z-a.z};
            double[] low={min.x,min.y,min.z},high={max.x,max.y,max.z};
            double enter=0,exit=1;
            for(int i=0;i<3;i++) {
                if(Math.abs(d[i])<1e-12) {
                    if(p[i]<low[i] || p[i]>high[i]) return Double.POSITIVE_INFINITY;
                } else {
                    double x=(low[i]-p[i])/d[i],y=(high[i]-p[i])/d[i];
                    enter=Math.max(enter,Math.min(x,y));exit=Math.min(exit,Math.max(x,y));
                    if(enter>exit) return Double.POSITIVE_INFINITY;
                }
            }
            return enter;
        }
    }
    public record Hit(String part,double fraction) {}
    private static Part part(String name,double x,double y,double z,
            double x0,double y0,double z0,double x1,double y1,double z1,double yaw,double pitch) {
        return new Part(name,new Point(x,y,z),new Point(x0,y0,z0),new Point(x1,y1,z1),yaw,pitch);
    }
    public static List<Part> parts(Model model,Pose pose) {
        var p=new ArrayList<Part>(7);
        double head=pose.headYaw-pose.bodyYaw;
        double stride=Math.cos(pose.phase*0.6662)*Math.max(0,Math.min(1,pose.speed));
        switch(model) {
            case CREEPER -> {
                p.add(part("cabeca",0,18,0,-4,0,-4,4,8,4,head,pose.headPitch));
                p.add(part("tronco",0,0,0,-4,6,-2,4,18,2,0,0));
                for(int x:new int[]{-2,2}) for(int z:new int[]{-4,4})
                    p.add(part("pata_"+x+"_"+z,x,6,z,-2,-6,-2,2,0,2,0,
                        stride*1.4*(x*z>0?1:-1)));
            }
            case ZOMBIE,SKELETON -> {
                boolean thin=model==Model.SKELETON;
                double arm=thin?1:2, leg=thin?1:2;
                p.add(part("cabeca",0,24,0,-4,0,-4,4,8,4,head,pose.headPitch));
                p.add(part("tronco",0,0,0,-4,12,-2,4,24,2,0,0));
                for(int s:new int[]{-1,1}) {
                    double pitch=pose.aggressive && !thin ? -Math.PI/2 : -s*stride;
                    p.add(part("braco_"+s,s*5,22,0,s<0?-2*arm+1:-1,-10,-arm,
                        s<0?1:2*arm-1,2,arm,0,pitch));
                    p.add(part("perna_"+s,s*1.9,12,0,-leg,-12,-leg,leg,0,leg,0,s*stride*1.4));
                }
            }
            case PIG -> {
                p.add(part("cabeca",0,12,6,-4,-4,0,4,4,8,head,pose.headPitch));
                p.add(part("focinho",0,12,6,-2,-3,8,2,0,9,head,pose.headPitch));
                p.add(part("tronco",0,0,0,-5,6,-8,5,14,8,0,0));
                for(int x:new int[]{-3,3}) for(int z:new int[]{-7,5})
                    p.add(part("pata_"+x+"_"+z,x,6,z,-2,-6,-2,2,0,2,0,
                        stride*1.4*(x*z>0?1:-1)));
            }
            case COW,SHEEP -> {
                boolean cow=model==Model.COW;
                int leg=12;
                p.add(part("cabeca",0,cow?20:18,cow?8:8,-4,-4,0,4,4,6,head,pose.headPitch));
                p.add(part("tronco",0,0,0,cow?-6:-4,leg,cow?-10:-9,cow?6:4,leg+10,cow?8:9,0,0));
                if(cow) {
                    p.add(part("focinho",0,20,8,-3,-4,6,3,-1,7,head,pose.headPitch));
                    p.add(part("ubere",0,0,0,-2,11,-10,2,12,-4,0,0));
                    for(int s:new int[]{-1,1})
                        p.add(part("chifre_"+s,0,20,8,s<0?-5:4,2,4,s<0?-4:5,5,5,head,pose.headPitch));
                }
                for(int x:new int[]{-4,4}) for(int z:new int[]{-7,5})
                    p.add(part("pata_"+x+"_"+z,x,leg,z,-2,-leg,-2,2,0,2,0,stride*1.4*(x*z>0?1:-1)));
            }
            case CHICKEN -> {
                p.add(part("cabeca",0,9,4,-2,0,-1,2,6,2,head,pose.headPitch));
                p.add(part("bico",0,9,4,-2,2,2,2,4,4,head,pose.headPitch));
                p.add(part("barbela",0,9,4,-1,0,1,1,2,3,head,pose.headPitch));
                p.add(part("tronco",0,0,0,-3,5,-4,3,11,4,0,0));
                for(int s:new int[]{-1,1}) {
                    p.add(part("asa_"+s,s*4,11,0,s<0?0:-1,-4,-3,s<0?1:0,0,3,0,0));
                    p.add(part("perna_"+s,s<0?-2:1,5,-1,-1,-5,0,2,0,3,0,s*stride));
                }
            }
            case ENDERMAN -> {
                p.add(part("cabeca",0,37,0,-4,0,-4,4,8,4,head,pose.headPitch));
                p.add(part("tronco",0,0,0,-4,26,-2,4,38,2,0,0));
                for(int s:new int[]{-1,1}) {
                    p.add(part("braco_"+s,s*5,36,0,-1,-28,-1,1,2,1,0,Math.max(-.4,Math.min(.4,-s*stride*.5))));
                    p.add(part("perna_"+s,s*2,29,0,-1,-30,-1,1,0,1,0,Math.max(-.4,Math.min(.4,s*stride*.5))));
                }
            }
        }
        return List.copyOf(p);
    }
    /** Interseção do segmento limitado à trajetória real, não de um raio infinito. */
    public static Hit hit(Model model,Pose pose,Point from,Point to,Point feet,double scale) {
        if(!(scale>0) || !Double.isFinite(scale)) return null;
        Point a=from.minus(feet).times(16/scale).yaw(-pose.bodyYaw);
        Point b=to.minus(feet).times(16/scale).yaw(-pose.bodyYaw);
        return hitLocal(parts(model,pose),a,b);
    }
    public static Hit hitParts(List<Part> parts,Pose pose,Point from,Point to,Point feet,double scale) {
        if(!(scale>0) || !Double.isFinite(scale)) return null;
        return hitLocal(parts,from.minus(feet).times(16/scale).yaw(-pose.bodyYaw),
            to.minus(feet).times(16/scale).yaw(-pose.bodyYaw));
    }
    private static Hit hitLocal(List<Part> parts,Point a,Point b) {
        Hit best=null;
        for(Part part:parts) {
            double f=part.intersect(a,b);
            if(Double.isFinite(f)&&(best==null||f<best.fraction)) best=new Hit(part.name,f);
        }
        return best;
    }
}
