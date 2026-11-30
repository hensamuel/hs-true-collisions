package dev.hs.htc.geometry;

/** Interseção de segmento com seis volumes do modelo, em pose de repouso.
 *  O corpo e a cabeça podem girar independentemente. Sem classes de renderização.
 */
public final class CreeperGeometry {
    private CreeperGeometry() {}
    public record Point(double x,double y,double z) {
        Point subtract(Point b) {return new Point(x-b.x,y-b.y,z-b.z);}
        Point scale(double s) {return new Point(x*s,y*s,z*s);}
        Point yaw(double a) {
            double c=Math.cos(a),s=Math.sin(a);
            return new Point(c*x-s*z,y,s*x+c*z);
        }
        Point pitch(double a) {
            double c=Math.cos(a),s=Math.sin(a);
            return new Point(x,c*y-s*z,s*y+c*z);
        }
    }
    private record Box(double x0,double y0,double z0,double x1,double y1,double z1) {}
    private static final Box[] BODY = {
        new Box(-4,6,-2,4,18,2),
        new Box(-4,0,-6,0,6,-2),new Box(0,0,-6,4,6,-2),
        new Box(-4,0,2,0,6,6),new Box(0,0,2,4,6,6)
    };
    private static final Box HEAD=new Box(-4,0,-4,4,8,4);
    private static final Point HEAD_PIVOT=new Point(0,18,0);

    /** Parâmetro t de 0 a 1, ou infinito quando não há interseção. */
    public static double hit(Point from,Point to,Point feet,double scale,
                             double bodyYaw,double headYaw,double headPitch) {
        if (!(scale>0) || !Double.isFinite(scale)) return Double.POSITIVE_INFINITY;
        double factor=16/scale;
        Point a=from.subtract(feet).scale(factor).yaw(-bodyYaw);
        Point b=to.subtract(feet).scale(factor).yaw(-bodyYaw);
        double best=Double.POSITIVE_INFINITY;
        for (Box box:BODY) best=Math.min(best,clip(a,b,box));
        Point ha=a.subtract(HEAD_PIVOT).yaw(bodyYaw-headYaw).pitch(-headPitch);
        Point hb=b.subtract(HEAD_PIVOT).yaw(bodyYaw-headYaw).pitch(-headPitch);
        return Math.min(best,clip(ha,hb,HEAD));
    }
    private static double clip(Point a,Point b,Box box) {
        double[] origin={a.x,a.y,a.z}, delta={b.x-a.x,b.y-a.y,b.z-a.z};
        double[] lo={box.x0,box.y0,box.z0}, hi={box.x1,box.y1,box.z1};
        double enter=0,exit=1;
        for (int i=0;i<3;i++) {
            if (Math.abs(delta[i])<1e-12) {
                if (origin[i]<lo[i] || origin[i]>hi[i]) return Double.POSITIVE_INFINITY;
            } else {
                double p=(lo[i]-origin[i])/delta[i],q=(hi[i]-origin[i])/delta[i];
                enter=Math.max(enter,Math.min(p,q));
                exit=Math.min(exit,Math.max(p,q));
                if (enter>exit) return Double.POSITIVE_INFINITY;
            }
        }
        return enter;
    }
}
