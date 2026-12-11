package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.Point;
import java.util.ArrayList;
import java.util.List;

public final class BlockSurfaceTest {
    private static void check(boolean ok,String name) {
        if(!ok) throw new AssertionError(name);
    }
    public static void main(String[] args) {
        // Plano diagonal z=x, normal externa (-x,0,+z).
        // Apenas os texels centrais 4..11 em ambas as direções.
        String mask="0000".repeat(4)+"0ff0".repeat(8)+"0000".repeat(4);
        BlockSurface face=BlockSurface.parse("0,1,0,1,1,1,0,0,0,0,0,16,16,0,"+mask);
        var hit=face.intersect(new Point(.5,.5,1),new Point(.5,.5,0));
        check(hit!=null&&Math.abs(hit.fraction()-.5)<1e-9,"raio no plano diagonal");
        check(face.intersect(new Point(.1,.5,1),new Point(.1,.5,0))==null,"texel transparente");
        check(face.intersect(new Point(.5,.1,1),new Point(.5,.1,0))==null,"recorte vertical");
        check(face.intersect(new Point(.5,.5,0),new Point(.5,.5,1))==null,"verso sem face");
        List<Point> edges=new ArrayList<>();
        face.edges((a,b)->{edges.add(a);edges.add(b);});
        check(edges.size()==64,"somente bordas do recorte");
        for(Point p:edges) check(Math.abs(p.x()-p.z())<1e-9,"aresta no plano, sem degraus");
        // UV espelhado: o primeiro texel é visível no lado direito.
        String first="0001".repeat(16);
        BlockSurface mirror=BlockSurface.parse("0,1,0,1,1,1,0,0,0,16,0,0,16,0,"+first);
        check(mirror.intersect(new Point(.97,.5,1),new Point(.97,.5,0))!=null,"UV espelhado");
        check(mirror.intersect(new Point(.03,.5,1),new Point(.03,.5,0))==null,"UV espelhado vazio");
        System.out.println("HTC: faces diagonais, alfa, contorno e UV espelhado validados.");
    }
}
