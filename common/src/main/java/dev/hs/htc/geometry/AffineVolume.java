package dev.hs.htc.geometry;

import java.util.ArrayList;
import java.util.List;
import dev.hs.htc.geometry.MobGeometry.Point;

/** Paralelepípedo com transformação afim completa, inclusive roll, escala e hierarquia. */
public record AffineVolume(String name,Point origin,Point x,Point y,Point z) {
    private static double dot(Point a,Point b){return a.x()*b.x()+a.y()*b.y()+a.z()*b.z();}
    private static Point cross(Point a,Point b){return new Point(a.y()*b.z()-a.z()*b.y(),a.z()*b.x()-a.x()*b.z(),a.x()*b.y()-a.y()*b.x());}
    private double determinant(){return dot(x,cross(y,z));}
    public boolean valid() {
        double d=determinant();
        return Double.isFinite(d)&&Math.abs(d)>1e-12&&Double.isFinite(dot(origin,origin));
    }
    private Point local(Point p,double d) {
        Point v=p.minus(origin);
        return new Point(dot(v,cross(y,z))/d,dot(v,cross(z,x))/d,dot(v,cross(x,y))/d);
    }
    public double intersect(Point from,Point to) {
        double d=determinant();
        if(!valid()) return Double.POSITIVE_INFINITY;
        Point a=local(from,d),b=local(to,d),v=b.minus(a);
        double[] start={a.x(),a.y(),a.z()},delta={v.x(),v.y(),v.z()};
        double enter=0,exit=1;
        for(int i=0;i<3;i++) {
            if(!Double.isFinite(start[i])||!Double.isFinite(delta[i])) return Double.POSITIVE_INFINITY;
            if(Math.abs(delta[i])<1e-12) {
                if(start[i]<0||start[i]>1) return Double.POSITIVE_INFINITY;
            } else {
                double p=-start[i]/delta[i],q=(1-start[i])/delta[i];
                enter=Math.max(enter,Math.min(p,q));exit=Math.min(exit,Math.max(p,q));
                if(enter>exit) return Double.POSITIVE_INFINITY;
            }
        }
        return enter;
    }
    public List<Point> corners(Point offset) {
        var result=new ArrayList<Point>(8);
        for(int i=0;i<8;i++) result.add(origin.plus(offset).plus(x.times(i&1))
            .plus(y.times((i>>1)&1)).plus(z.times((i>>2)&1)));
        return List.copyOf(result);
    }
    public static MobGeometry.Hit nearest(List<AffineVolume> volumes,Point from,Point to) {
        MobGeometry.Hit result=null;
        for(var volume:volumes) {
            double f=volume.intersect(from,to);
            if(Double.isFinite(f)&&(result==null||f<result.fraction())) result=new MobGeometry.Hit(volume.name(),f);
        }
        return result;
    }
}
