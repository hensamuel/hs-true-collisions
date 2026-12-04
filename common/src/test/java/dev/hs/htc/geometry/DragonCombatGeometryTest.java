package dev.hs.htc.geometry;

import java.util.List;
import dev.hs.htc.geometry.MobGeometry.Point;

public final class DragonCombatGeometryTest {
    public static void main(String[] args) {
        var centers=List.of(new Point(0,1,-6),new Point(0,1,-4),new Point(0,1,0),
            new Point(0,1,3),new Point(0,1,5),new Point(0,1,7),new Point(-4,1,0),new Point(4,1,0));
        var shapes=DragonCombatGeometry.build(centers,0,.25);
        if(shapes.size()<30) throw new AssertionError("Geometria incompleta");
        for(int i=0;i<8;i++) {
            final int id=i;
            if(shapes.stream().noneMatch(s->s.part()==id)) throw new AssertionError("Parte ausente "+i);
        }
        var head=DragonCombatGeometry.nearest(shapes,new Point(0,1,-9),new Point(0,1,-5.8),false,i->true);
        if(head==null||head.part()!=0) throw new AssertionError("Cabeça");
        if(DragonCombatGeometry.nearest(shapes,new Point(0,1,-9),new Point(0,1,-5.8),false,i->i!=0)!=null)
            throw new AssertionError("Predicado");
        if(DragonCombatGeometry.nearest(shapes,new Point(0,8,-9),new Point(0,8,9),false,i->true)!=null)
            throw new AssertionError("Vão");
        if(DragonCombatGeometry.region("root/body/head/jaw#0")!=DragonCombatGeometry.Region.HEAD||
            DragonCombatGeometry.region("root/tail_12#1")!=DragonCombatGeometry.Region.TAIL||
            DragonCombatGeometry.region("root/body/left_wing/left_wing_tip#1")!=DragonCombatGeometry.Region.WING)
            throw new AssertionError("Classificação");
        if(DragonCombatGeometry.associate(DragonCombatGeometry.Region.TAIL,new Point(0,1,7.5),centers)!=5||
            DragonCombatGeometry.associate(DragonCombatGeometry.Region.WING,new Point(8,1,0),centers)!=7)
            throw new AssertionError("Associação");
        if(shapes.equals(DragonCombatGeometry.build(centers,0,0))) throw new AssertionError("Animação");
        if(!DragonCombatGeometry.build(List.of(),0,0).isEmpty()) throw new AssertionError("Fallback");
        System.out.println("HTC: volumes do dragão, oito alvos, vãos, predicados e animação validados.");
    }
}
