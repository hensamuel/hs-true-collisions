package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Aproximação independente de renderer, em blocos, com os oito alvos vanilla.
 *  Centros das partes e fase de voo vêm da própria simulação do jogo.
 */
public final class DragonCombatGeometry {
    private DragonCombatGeometry() {}
    public enum Region { HEAD, NECK, BODY, TAIL, WING }
    public record Shape(int part, AffineVolume volume) {}
    public record Impact(int part,double fraction) {}
    public static Region region(String path) {
        String[] names=path.toLowerCase(Locale.ROOT).split("/");
        for(int i=names.length-1;i>=0;i--) {
            String n=names[i].split("#",2)[0];
            if(n.equals("head")||n.equals("jaw")) return Region.HEAD;
            if(n.startsWith("neck")) return Region.NECK;
            if(n.startsWith("tail")) return Region.TAIL;
            if(n.contains("wing")) return Region.WING;
            if(n.equals("body")||n.contains("leg")||n.contains("foot")) return Region.BODY;
        }
        return Region.BODY;
    }
    private static double dot(Point a,Point b){return a.x()*b.x()+a.y()*b.y()+a.z()*b.z();}
    private static Point cross(Point a,Point b){return new Point(a.y()*b.z()-a.z()*b.y(),a.z()*b.x()-a.x()*b.z(),a.x()*b.y()-a.y()*b.x());}
    private static Point unit(Point p,Point fallback){double l=Math.sqrt(dot(p,p));return l>1e-8&&Double.isFinite(l)?p.times(1/l):fallback;}
    private static Point lerp(Point a,Point b,double t){return a.plus(b.minus(a).times(t));}
    private static final Point UP=new Point(0,1,0), X=new Point(1,0,0), Z=new Point(0,0,1);
    private static AffineVolume segment(String name,Point start,Point end,double width,double height) {
        Point dz=end.minus(start), forward=unit(dz,Z);
        Point right=unit(cross(UP,forward),X),up=unit(cross(forward,right),UP);
        Point x=right.times(width),y=up.times(height);
        return new AffineVolume(name,start.minus(x.times(.5)).minus(y.times(.5)),x,y,dz);
    }
    private static void add(List<Shape> out,int id,AffineVolume v) {
        if(v.valid()) out.add(new Shape(id,v));
    }
    public static List<Shape> build(List<Point> centers,double yaw,double flap) {
        if(centers.size()!=8||!Double.isFinite(yaw)||!Double.isFinite(flap)) return List.of();
        for(Point p:centers) if(!Double.isFinite(dot(p,p))) return List.of();
        Point head=centers.get(0),neck=centers.get(1),body=centers.get(2);
        Point forward=unit(head.minus(body),new Point(Math.sin(yaw),0,-Math.cos(yaw)));
        Point horizontal=unit(new Point(forward.x(),0,forward.z()),Z);
        Point right=unit(cross(UP,horizontal),X);
        var out=new ArrayList<Shape>();
        add(out,0,segment("head",head.minus(forward.times(.65)),head.plus(forward.times(.85)),1.0,1.0));
        add(out,0,segment("jaw",head.plus(forward.times(.25)).minus(UP.times(.38)),head.plus(forward.times(1.05)).minus(UP.times(.38)),.8,.25));
        add(out,2,segment("body",body.minus(forward.times(1.45)),body.plus(forward.times(1.2)),1.6,1.6));
        Point[] chain={body.plus(forward.times(1.0)),neck,head.minus(forward.times(.45))};
        for(int j=0;j<2;j++) for(int i=0;i<3;i++) {
            double start=i/3d,end=(i+1)/3d;
            add(out,1,segment("neck_"+j+"_"+i,lerp(chain[j],chain[j+1],start),lerp(chain[j],chain[j+1],end),.65,.65));
        }
        Point last=body.minus(forward.times(1.25));
        for(int i=3;i<=5;i++) {
            Point next=centers.get(i);
            for(int j=0;j<3;j++) add(out,i,segment("tail_"+i+"_"+j,lerp(last,next,j/3d),lerp(last,next,(j+1)/3d),.75-(i-3)*.12,.75-(i-3)*.12));
            if(i==5) {
                Point tip=next.plus(unit(next.minus(last),forward.times(-1)).times(1.7));
                add(out,i,segment("tail_tip",next,tip,.38,.38));
            }
            last=next;
        }
        double angle=Math.cos(flap*Math.PI*2)*.65;
        for(int i=6;i<=7;i++) {
            Point direction=right.times(dot(centers.get(i).minus(body),right)<0?-1:1);
            Point root=body.plus(direction.times(.65)).plus(UP.times(.45));
            Point elbow=root.plus(direction.times(3.1*Math.cos(angle))).plus(UP.times(3.1*Math.sin(angle)));
            Point tip=elbow.plus(direction.times(3.2*Math.cos(angle-.22))).plus(UP.times(3.2*Math.sin(angle-.22))).minus(horizontal.times(.35));
            add(out,i,segment("wing_bone",root,elbow,.23,.23));
            add(out,i,segment("wing_tip_bone",elbow,tip,.16,.16));
            // Membranas em tiras afiladas, não uma caixa preenchendo toda a asa.
            Point backward=horizontal.times(-1);
            for(int j=0;j<4;j++) {
                Point start=lerp(root,elbow,j/4d),end=lerp(root,elbow,(j+1)/4d);
                Point span=end.minus(start),chord=backward.times(2.7-.3*j);
                Point normal=unit(cross(span,chord),UP).times(.06);
                add(out,i,new AffineVolume("wing_membrane_"+j,start.minus(normal.times(.5)),span,normal,chord));
            }
            for(int j=0;j<4;j++) {
                Point start=lerp(elbow,tip,j/4d),end=lerp(elbow,tip,(j+1)/4d);
                Point span=end.minus(start),chord=backward.times(1.5-.32*j);
                Point normal=unit(cross(span,chord),UP).times(.06);
                add(out,i,new AffineVolume("wing_tip_membrane_"+j,start.minus(normal.times(.5)),span,normal,chord));
            }
        }
        return List.copyOf(out);
    }
    public static int associate(Region region,Point location,List<Point> centers) {
        if(centers.size()!=8) throw new IllegalArgumentException("Oito partes esperadas");
        if(region==Region.HEAD) return 0;
        if(region==Region.NECK) return 1;
        if(region==Region.BODY) return 2;
        int first=region==Region.TAIL?3:6,last=region==Region.TAIL?5:7;
        int best=first;double distance=Double.POSITIVE_INFINITY;
        for(int i=first;i<=last;i++) {
            Point delta=location.minus(centers.get(i));double d=dot(delta,delta);
            if(d<distance){distance=d;best=i;}
        }
        return best;
    }
    public static Impact nearest(List<Shape> shapes,Point from,Point to,boolean includeInside,java.util.function.IntPredicate allowed) {
        Impact best=null;
        for(Shape shape:shapes) {
            if(!allowed.test(shape.part())) continue;
            double f=shape.volume().intersect(from,to);
            if(Double.isFinite(f)&&(includeInside||f>0)&&(best==null||f<best.fraction()))
                best=new Impact(shape.part(),f);
        }
        return best;
    }
}
