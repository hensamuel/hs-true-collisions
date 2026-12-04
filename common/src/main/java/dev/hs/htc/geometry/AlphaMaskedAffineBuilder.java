package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.Point;
import java.util.ArrayList;
import java.util.List;

/** Mapeamento UV afim de um quadrilátero plano. UVs normalizados, inclusive espelhados. */
public final class AlphaMaskedAffineBuilder {
    private AlphaMaskedAffineBuilder(){}
    public record Vertex(Point position,double u,double v){}
    private static Point cross(Point a,Point b) {
        return new Point(a.y()*b.z()-a.z()*b.y(),a.z()*b.x()-a.x()*b.z(),a.x()*b.y()-a.y()*b.x());
    }
    private static double length(Point p){return Math.sqrt(p.x()*p.x()+p.y()*p.y()+p.z()*p.z());}
    /** null significa face degenerada/não suportada; lista vazia significa alfa inteiramente zero. */
    public static List<AffineVolume> build(String name,AlphaMask mask,List<Vertex> vertices,double thickness) {
        if(vertices.size()!=4||!(thickness>0)) return null;
        Vertex a=vertices.get(0),b=vertices.get(1),c=vertices.get(3);
        double du=b.u-a.u,dv=b.v-a.v,eu=c.u-a.u,ev=c.v-a.v,det=du*ev-dv*eu;
        if(Math.abs(det)<1e-10) return null;
        Point d=b.position.minus(a.position),e=c.position.minus(a.position);
        Point u=d.times(ev/det).minus(e.times(dv/det)),v=e.times(du/det).minus(d.times(eu/det));
        Point base=a.position.minus(u.times(a.u)).minus(v.times(a.v));
        Point normal=cross(u,v);double size=length(normal);
        if(!(size>1e-10)||!Double.isFinite(size)) return null;
        normal=normal.times(thickness/size);
        double minU=1,minV=1,maxU=0,maxV=0;
        for(Vertex q:vertices) {
            if(!Double.isFinite(q.u)||!Double.isFinite(q.v)||q.u<0||q.v<0||q.u>1||q.v>1) return null;
            if(length(base.plus(u.times(q.u)).plus(v.times(q.v)).minus(q.position))>1e-5) return null;
            minU=Math.min(minU,q.u);maxU=Math.max(maxU,q.u);minV=Math.min(minV,q.v);maxV=Math.max(maxV,q.v);
        }
        for(Vertex q:vertices) if((Math.abs(q.u-minU)>1e-6&&Math.abs(q.u-maxU)>1e-6)||
            (Math.abs(q.v-minV)>1e-6&&Math.abs(q.v-maxV)>1e-6)) return null;
        int x0=(int)Math.floor(minU*mask.width()+1e-6),x1=(int)Math.ceil(maxU*mask.width()-1e-6);
        int y0=(int)Math.floor(minV*mask.height()+1e-6),y1=(int)Math.ceil(maxV*mask.height()-1e-6);
        if(x0>=x1||y0>=y1) return null;
        var out=new ArrayList<AffineVolume>();
        for(var r:mask.rectangles(x0,y0,x1,y1)) {
            double s=Math.max(minU,r.x0()/(double)mask.width()),ss=Math.min(maxU,r.x1()/(double)mask.width());
            double t=Math.max(minV,r.y0()/(double)mask.height()),tt=Math.min(maxV,r.y1()/(double)mask.height());
            if(ss<=s||tt<=t) continue;
            var volume=new AffineVolume(name+"_"+r.x0()+"_"+r.y0(),
                base.plus(u.times(s)).plus(v.times(t)).minus(normal.times(.5)),
                u.times(ss-s),v.times(tt-t),normal);
            if(volume.valid()) out.add(volume);
        }
        return List.copyOf(out);
    }
}
