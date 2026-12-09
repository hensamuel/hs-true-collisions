package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.Point;
import dev.hs.htc.geometry.MobGeometry.Pose;

public final class PlayerGeometryTest {
    private static void check(boolean condition,String reason) {
        if(!condition) throw new AssertionError(reason);
    }
    public static void main(String[] args) {
        var idle=new Pose(0,0,0,0,0,false);
        var feet=new Point(0,0,0);
        var wide=PlayerGeometry.parts(idle,false,false);
        var slim=PlayerGeometry.parts(idle,true,false);
        check(wide.size()==6&&slim.size()==6,"Seis partes anatômicas");
        // Coordenadas em pixels para testar o perfil sem escala.
        var arm=MobGeometry.hitParts(wide,idle,new Point(7.5,20,-8),new Point(7.5,20,8),feet,16);
        check(arm!=null&&arm.part().equals("braco_esquerdo"),"Braço clássico");
        check(MobGeometry.hitParts(slim,idle,new Point(7.5,20,-8),new Point(7.5,20,8),feet,16)==null,"Exterior slim");
        check(MobGeometry.hitParts(wide,idle,new Point(7,30,-8),new Point(7,30,8),feet,16)==null,"Vazio ao lado da cabeça");
        var crouch=PlayerGeometry.parts(idle,false,true);
        check(MobGeometry.hitParts(crouch,idle,new Point(0,30,-8),new Point(0,30,8),feet,16)==null,"Altura agachada");
        check(MobGeometry.hitParts(wide,idle,new Point(0,30,-8),new Point(0,30,8),feet,16)!=null,"Cabeça em pé");
        var walk=new Pose(0,0,0,0,1,false);
        check(!PlayerGeometry.parts(walk,false,false).equals(wide),"Animação de caminhada");
        var yaw=new Pose(Math.PI/2,Math.PI/2,0,0,0,false);
        check(MobGeometry.hitParts(PlayerGeometry.parts(yaw,false,false),yaw,
            new Point(7.5,20,-8).yaw(Math.PI/2),new Point(7.5,20,8).yaw(Math.PI/2),feet,16)!=null,"Rotação global");
        check(ModelPartPolicy.playerOverlay("root/right_arm/right_sleeve"),"Manga");
        check(ModelPartPolicy.playerOverlay("root/body/jacket"),"Jaqueta");
        check(ModelPartPolicy.playerOverlay("root/head/hat"),"Chapéu");
        check(ModelPartPolicy.playerOverlay("root/left_leg/left_pants"),"Calça");
        check(!ModelPartPolicy.playerOverlay("root/right_arm"),"Braço base");
        System.out.println("HTC: seis partes do player, slim, vazio, agachamento, caminhada, rotação e camadas validados.");
    }
}
