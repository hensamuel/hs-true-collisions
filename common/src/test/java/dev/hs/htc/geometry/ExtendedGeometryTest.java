package dev.hs.htc.geometry;

import dev.hs.htc.geometry.CreeperGeometry.Point;

public final class ExtendedGeometryTest {
    public static void main(String[] args) {
        for (boolean x:new boolean[]{false,true}) for (boolean wall:new boolean[]{false,true}) {
            var boxes=GateGeometry.boxes(x,wall);
            check(boxes.size()==5 && boxes==GateGeometry.boxes(x,wall));
            check(boxes.stream().mapToInt(FenceGeometry.Box::maxY).max().orElseThrow()==(wall?13:16));
            check(boxes.stream().allMatch(b->x? b.minX()==7 && b.maxX()==9 : b.minZ()==7 && b.maxZ()==9));
        }
        var feet=new Point(0,0,0);
        check(hit(new Point(0,1.4,-2),new Point(0,1.4,2),feet,0));
        check(!hit(new Point(-2,.8,.2),new Point(2,.8,.2),feet,0));
        check(hit(new Point(-2,.8,.2),new Point(2,.8,.2),feet,Math.PI/2));
        check(!hit(new Point(-2,.2,0),new Point(2,.2,0),feet,0));
        check(hit(new Point(-2,.2,.25),new Point(2,.2,.25),feet,0));
        check(!hit(new Point(0,2,-2),new Point(0,2,2),feet,0));
        check(!hit(new Point(0,1.4,-2),new Point(0,1.4,-1),feet,0));
        check(Double.isFinite(CreeperGeometry.hit(new Point(0,2.8,-2),new Point(0,2.8,2),feet,2,0,0,0)));
        System.out.println("HTC: 4 estados de portão e 8 cenários de impacto validados.");
    }
    private static boolean hit(Point a,Point b,Point feet,double yaw) {
        return Double.isFinite(CreeperGeometry.hit(a,b,feet,1,yaw,yaw,0));
    }
    private static void check(boolean ok) {if(!ok) throw new AssertionError("Geometria estendida inconsistente");}
}
