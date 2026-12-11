package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.Point;

/** Face afim com UV e máscara alfa; independente de Minecraft e do renderizador. */
public final class BlockSurface {
    private final Point o,u,v,n;
    private final double u0,v0,u1,v1;
    private final int rotation;
    private final int[] mask;
    private BlockSurface(Point o,Point p,Point q,double u0,double v0,double u1,double v1,int rotation,int[] mask) {
        this.o=o;this.u=p.minus(o);this.v=q.minus(o);this.n=cross(v,u);
        this.u0=u0;this.v0=v0;this.u1=u1;this.v1=v1;this.rotation=rotation;this.mask=mask;
        if(dot(n,n)<1e-16) throw new IllegalArgumentException("Face degenerada");
    }
    public static BlockSurface parse(String text) {
        String[] f=text.split(",",-1);
        if(f.length!=15||f[14].length()!=64) throw new IllegalArgumentException("Face inválida");
        double[] a=new double[13];
        for(int i=0;i<a.length;i++) {
            a[i]=Double.parseDouble(f[i]);
            if(!Double.isFinite(a[i])||Math.abs(a[i])>32) throw new IllegalArgumentException("Coordenada inválida");
        }
        int rotation=Integer.parseInt(f[13]);
        if(rotation!=0&&rotation!=90&&rotation!=180&&rotation!=270) throw new IllegalArgumentException("Rotação UV");
        int[] mask=new int[16];
        for(int y=0;y<16;y++) mask[y]=Integer.parseInt(f[14].substring(y*4,y*4+4),16);
        return new BlockSurface(new Point(a[0],a[1],a[2]),new Point(a[3],a[4],a[5]),new Point(a[6],a[7],a[8]),
            a[9],a[10],a[11],a[12],rotation,mask);
    }
    private static double dot(Point a,Point b){return a.x()*b.x()+a.y()*b.y()+a.z()*b.z();}
    private static Point cross(Point a,Point b){return new Point(a.y()*b.z()-a.z()*b.y(),a.z()*b.x()-a.x()*b.z(),a.x()*b.y()-a.y()*b.x());}
    private static int texel(double value){return Math.max(0,Math.min(15,(int)Math.floor(value)));}
    private boolean visible(double s,double t) {
        double x=s,y=t;
        switch(rotation) {
            case 90 -> {x=t;y=1-s;}
            case 180 -> {x=1-s;y=1-t;}
            case 270 -> {x=1-t;y=s;}
        }
        return (mask[texel(v0+y*(v1-v0))]&(1<<texel(u0+x*(u1-u0))))!=0;
    }
    public record Hit(double fraction,int side){}
    public Hit intersect(Point from,Point to) {
        Point d=to.minus(from);
        double denom=dot(n,d);
        // Só a face visível do quad; o verso tem seu próprio UV quando existe.
        if(denom>=-1e-12) return null;
        double f=dot(n,o.minus(from))/denom;
        if(f<0||f>1) return null;
        Point p=from.plus(d.times(f));
        if(p.x()<-1e-7||p.y()<-1e-7||p.z()<-1e-7||p.x()>1+1e-7||p.y()>1+1e-7||p.z()>1+1e-7) return null;
        Point r=p.minus(o);
        double uu=dot(u,u),vv=dot(v,v),uv=dot(u,v),ru=dot(r,u),rv=dot(r,v);
        double det=uu*vv-uv*uv;
        if(det<1e-16) return null;
        double s=(ru*vv-rv*uv)/det,t=(rv*uu-ru*uv)/det;
        if(s<-1e-8||s>1+1e-8||t<-1e-8||t>1+1e-8||!visible(s,t)) return null;
        double x=Math.abs(n.x()),y=Math.abs(n.y()),z=Math.abs(n.z());
        int side=x>=y&&x>=z?(n.x()<0?0:1):y>=z?(n.y()<0?2:3):(n.z()<0?4:5);
        return new Hit(f,side);
    }
}
