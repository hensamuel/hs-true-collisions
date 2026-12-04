package dev.hs.htc.geometry;

import java.util.List;
import dev.hs.htc.geometry.MobGeometry.Point;

public final class AffineVolumeTest {
    public static void main(String[] args) {
        Point zero=new Point(0,0,0);
        var box=new AffineVolume("rotated",new Point(2,3,4),new Point(0,2,0),new Point(-1,0,0),new Point(0,0,-3));
        check(box.valid());
        check(Math.abs(box.intersect(new Point(1.5,4,6),new Point(1.5,4,0))-1d/3)<1e-9);
        check(!Double.isFinite(box.intersect(new Point(3,4,6),new Point(3,4,0))));
        check(!Double.isFinite(box.intersect(new Point(1.5,4,6),new Point(1.5,4,5))));
        var corners=box.corners(zero);
        check(corners.size()==8 && corners.get(7).equals(new Point(1,5,1)));
        var shear=new AffineVolume("shear",zero,new Point(1,1,0),new Point(0,1,0),new Point(0,0,2));
        check(shear.valid());
        Point center=shear.corners(zero).get(7).times(.5);
        check(shear.intersect(center,center)==0);
        check(!new AffineVolume("flat",zero,zero,new Point(0,1,0),new Point(0,0,1)).valid());
        var near=new AffineVolume("near",new Point(1,3,5),new Point(1,0,0),new Point(0,2,0),new Point(0,0,1));
        check(AffineVolume.nearest(List.of(box,near),new Point(1.5,4,7),new Point(1.5,4,0)).part().equals("near"));
        System.out.println("HTC: volumes afins, rotação, escala, cisalhamento, raios e vértices validados.");
    }
    private static void check(boolean valid){if(!valid) throw new AssertionError("Volume afim inválido");}
}
