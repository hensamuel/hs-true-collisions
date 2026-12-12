package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.Point;

/** Face afim com UV e máscara alfa; independente de Minecraft e do renderizador. */
public final class BlockSurface {
    private final Point o,u,v,n;
    private final double u0,v0,u1,v1;
    private final int rotation;
    private final int[] mask;
    private final boolean paired;
    private BlockSurface(Point o,Point p,Point q,double u0,double v0,double u1,double v1,int rotation,int[] mask,boolean paired) {
        this.o=o;this.u=p.minus(o);this.v=q.minus(o);this.n=cross(v,u);
        this.u0=u0;this.v0=v0;this.u1=u1;this.v1=v1;this.rotation=rotation;this.mask=mask;this.paired=paired;
        if(dot(n,n)<1e-16) throw new IllegalArgumentException("Face degenerada");
    }
    public static BlockSurface parse(String text) {
        String[] f=text.split(",",-1);
        if((f.length!=15&&f.length!=16)||f[14].length()!=64||
            (f.length==16&&!f[15].equals("0")&&!f[15].equals("1"))) throw new IllegalArgumentException("Face inválida");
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
            a[9],a[10],a[11],a[12],rotation,mask,f.length==16&&f[15].equals("1"));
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
    /** Só elimina o verso de planos com duas faces coincidentes, não as arestas de sólidos. */
    public boolean outlineVisible(Point viewer) {
        return !paired||viewer==null||dot(n,viewer.minus(o))>1e-10;
    }
    private record FaceKey(Point o,Point u,Point v,double u0,double v0,double u1,double v1,int rotation,boolean paired){}
    private FaceKey key(){return new FaceKey(o,u,v,u0,v0,u1,v1,rotation,paired);}
    /** Une máscaras de camadas coplanares com o mesmo UV (ex.: redstone e overlay). */
    public static java.util.List<BlockSurface> merge(java.util.List<BlockSurface> faces) {
        var merged=new java.util.LinkedHashMap<FaceKey,BlockSurface>();
        for(BlockSurface face:faces) merged.merge(face.key(),face,(a,b)->{
            int[] mask=a.mask.clone();
            for(int i=0;i<16;i++) mask[i]|=b.mask[i];
            return new BlockSurface(a.o,a.o.plus(a.u),a.o.plus(a.v),a.u0,a.v0,a.u1,a.v1,a.rotation,mask,a.paired);
        });
        return java.util.List.copyOf(merged.values());
    }
    @FunctionalInterface public interface EdgeConsumer {void edge(Point a,Point b);}
    // Divide o plano nos limites reais dos texels, inclusive UV parcial/espelhado.
    private static double[] cuts(double a,double b) {
        var result=new java.util.TreeSet<Double>();
        result.add(0d);result.add(1d);
        if(Math.abs(b-a)>1e-12) for(int i=0;i<=16;i++) {
            double t=(i-a)/(b-a);
            if(t>1e-10&&t<1-1e-10) result.add(t);
        }
        return result.stream().mapToDouble(Double::doubleValue).toArray();
    }
    private Point at(double s,double t){return o.plus(u.times(s)).plus(v.times(t));}
    private static void clippedEdge(Point a,Point b,EdgeConsumer out) {
        Point d=b.minus(a);
        double[] start={a.x(),a.y(),a.z()},delta={d.x(),d.y(),d.z()};
        double low=0,high=1;
        for(int i=0;i<3;i++) {
            if(Math.abs(delta[i])<1e-12) {
                if(start[i]<-1e-7||start[i]>1+1e-7) return;
            } else {
                double p=-start[i]/delta[i],q=(1-start[i])/delta[i];
                low=Math.max(low,Math.min(p,q));high=Math.min(high,Math.max(p,q));
                if(low>=high) return;
            }
        }
        out.edge(a.plus(d.times(low)),a.plus(d.times(high)));
    }
    public void edges(EdgeConsumer out) {
        double[] sx,ty;
        switch(rotation) {
            case 90 -> {sx=cuts(v1,v0);ty=cuts(u0,u1);}
            case 180 -> {sx=cuts(u1,u0);ty=cuts(v1,v0);}
            case 270 -> {sx=cuts(v0,v1);ty=cuts(u1,u0);}
            default -> {sx=cuts(u0,u1);ty=cuts(v0,v1);}
        }
        int nx=sx.length-1,ny=ty.length-1;
        boolean[][] solid=new boolean[ny][nx];
        for(int y=0;y<ny;y++) for(int x=0;x<nx;x++)
            solid[y][x]=visible((sx[x]+sx[x+1])*.5,(ty[y]+ty[y+1])*.5);
        for(int y=0;y<ny;y++) for(int x=0;x<nx;x++) if(solid[y][x]) {
            if(x==0||!solid[y][x-1]) clippedEdge(at(sx[x],ty[y]),at(sx[x],ty[y+1]),out);
            if(x==nx-1||!solid[y][x+1]) clippedEdge(at(sx[x+1],ty[y]),at(sx[x+1],ty[y+1]),out);
            if(y==0||!solid[y-1][x]) clippedEdge(at(sx[x],ty[y]),at(sx[x+1],ty[y]),out);
            if(y==ny-1||!solid[y+1][x]) clippedEdge(at(sx[x],ty[y+1]),at(sx[x+1],ty[y+1]),out);
        }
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
