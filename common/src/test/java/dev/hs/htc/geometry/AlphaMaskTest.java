package dev.hs.htc.geometry;

import java.util.List;
import java.io.StringReader;
import dev.hs.htc.geometry.MobGeometry.Point;
import dev.hs.htc.geometry.AlphaMaskedAffineBuilder.Vertex;

public final class AlphaMaskTest {
    public static void main(String[] args) throws Exception {
        AlphaMask mask=AlphaMask.read(new StringReader("4 4\n0000\n0110\n0100\n0000\n"));
        var vertices=List.of(new Vertex(new Point(0,0,0),.25,.25),
            new Vertex(new Point(2,0,0),.75,.25),
            new Vertex(new Point(2,2,0),.75,.75),
            new Vertex(new Point(0,2,0),.25,.75));
        var volumes=AlphaMaskedAffineBuilder.build("wing",mask,vertices,.02);
        check(volumes!=null&&volumes.size()==2,"retângulos");
        check(AffineVolume.nearest(volumes,new Point(.5,.5,-1),new Point(.5,.5,1))!=null,"opaco");
        check(AffineVolume.nearest(volumes,new Point(1.5,1.5,-1),new Point(1.5,1.5,1))==null,"recorte");
        check(AffineVolume.nearest(volumes,new Point(-.5,.5,-1),new Point(-.5,.5,1))==null,"fora do UV");
        var mirrored=List.of(new Vertex(new Point(2,0,0),.25,.25),
            new Vertex(new Point(0,0,0),.75,.25),
            new Vertex(new Point(0,2,0),.75,.75),
            new Vertex(new Point(2,2,0),.25,.75));
        var mirror=AlphaMaskedAffineBuilder.build("mirror",mask,mirrored,.02);
        check(AffineVolume.nearest(mirror,new Point(.5,1.5,-1),new Point(.5,1.5,1))==null,"UV espelhado");
        check(AffineVolume.nearest(mirror,new Point(1.5,1.5,-1),new Point(1.5,1.5,1))!=null,"espelho sólido");
        var rotated=vertices.stream().map(v->new Vertex(v.position().yaw(.7).pitch(.4),v.u(),v.v())).toList();
        var transformed=AlphaMaskedAffineBuilder.build("rotated",mask,rotated,.02);
        Point a=new Point(.5,.5,-1).yaw(.7).pitch(.4),b=new Point(.5,.5,1).yaw(.7).pitch(.4);
        check(AffineVolume.nearest(transformed,a,b)!=null,"rotação");
        check(AlphaMaskedAffineBuilder.build("flat",mask,List.of(vertices.get(0),vertices.get(0),vertices.get(0),vertices.get(0)),.02)==null,"degenerado");
        System.out.println("HTC: máscara alfa, sub-região UV, espelho, rotação e vãos validados.");
    }
    private static void check(boolean ok,String name){if(!ok) throw new AssertionError(name);}
}
