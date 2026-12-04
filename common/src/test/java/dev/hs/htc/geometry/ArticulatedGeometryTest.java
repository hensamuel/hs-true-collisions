package dev.hs.htc.geometry;

import dev.hs.htc.geometry.MobGeometry.*;

public final class ArticulatedGeometryTest {
    private static final Point ORIGIN=new Point(0,0,0);
    private static final Pose REST=new Pose(0,0,0,0,0,false);
    public static void main(String[] args) {
        for(int dir=0;dir<4;dir++) for(boolean wall:new boolean[]{false,true})
            for(boolean open:new boolean[]{false,true}) {
                var boxes=GateGeometry.boxes(dir,wall,open);
                check(boxes==GateGeometry.boxes(dir,wall,open),"cache");
                check(boxes.size()==(open?8:5),"partes");
                check(open?GateGeometry.collisionBoxes(dir,wall,true).isEmpty():GateGeometry.collisionBoxes(dir,wall,false)==boxes,"colisão independente da seleção");
                check(boxes.stream().mapToInt(FenceGeometry.Box::maxY).max().orElseThrow()==(wall?13:16),"altura");
                check(solid(dir,wall,open,8,wall?5:8,8)==!open,"passagem central");
                if(open) {
                    int[][] tip={{1,14},{2,1},{15,2},{14,15}};
                    check(solid(dir,wall,true,tip[dir][0],wall?5:8,tip[dir][1]),"folha aberta");
                }
            }
        for(Model model:Model.values()) {
            var parts=MobGeometry.parts(model,REST);
            check(parts.size()==(switch(model){case PIG->7;case COW->10;case CHICKEN->8;default->6;}),"número de partes");
            for(Part part:parts) {
                Point pivot=part.pivot(), min=part.min(),max=part.max();
                Point mid=new Point((pivot.x()+(min.x()+max.x())/2)/16,
                    (pivot.y()+(min.y()+max.y())/2)/16,
                    (pivot.z()+(min.z()+max.z())/2)/16);
                check(MobGeometry.hit(model,REST,mid,mid,ORIGIN,1)!=null,"interior "+part.name());
            }
            check(MobGeometry.hit(model,REST,new Point(4,0,4),new Point(5,0,5),ORIGIN,1)==null,"fora");
        }
        check(hit(Model.SKELETON,REST,new Point(0,0.3,-1),new Point(0,0.3,1))==null,"entre pernas");
        check(hit(Model.SKELETON,REST,new Point(0.12,0.3,-1),new Point(0.12,0.3,1))!=null,"perna");
        check(hit(Model.ZOMBIE,REST,new Point(0,1.7,-1),new Point(0,1.7,1)).part().equals("cabeca"),"cabeça");
        check(hit(Model.CREEPER,REST,new Point(0,0.2,-0.1),new Point(0,0.2,0.1))==null,"vão");
        check(hit(Model.PIG,REST,new Point(0,0.6,2),new Point(0,0.6,0)).part().equals("focinho"),"focinho");
        Pose walk=new Pose(0,0,0,0,1,false);
        check(MobGeometry.parts(Model.SKELETON,walk).stream().filter(p->p.name().startsWith("perna")).allMatch(p->Math.abs(p.pitch())>1),"articulação");
        check(MobGeometry.parts(Model.ZOMBIE,new Pose(0,0,0,0,0,true)).stream().filter(p->p.name().startsWith("braco")).allMatch(p->p.pitch()==-Math.PI/2),"ataque");
        Pose rotated=new Pose(Math.PI/2,Math.PI/2,0,0,0,false);
        check(hit(Model.PIG,rotated,new Point(-2,0.6,0),new Point(0,0.6,0)).part().equals("focinho"),"rotação");
        check(MobGeometry.hit(Model.ZOMBIE,REST,new Point(0,3.4,-2),new Point(0,3.4,2),ORIGIN,2)!=null,"escala");
        // Os vértices do F3+B devem coincidir com a transformação usada pelo impacto.
        var pose=new Pose(.8,1.2,.3,1,.6,false);
        var feet=new Point(3,4,5);
        for(var part:MobGeometry.parts(Model.ZOMBIE,pose)) {
            var corners=part.corners(pose,feet,1.3);
            check(corners.size()==8,"oito vértices");
            Point c=corners.get(0).plus(corners.get(7)).times(.5);
            check(MobGeometry.hitParts(java.util.List.of(part),pose,c,c,feet,1.3)!=null,"centro do volume desenhado");
        }
        System.out.println("HTC: 16 estados de portão, seleção separada e 8 modelos articulados validados.");
    }
    private static Hit hit(Model m,Pose p,Point a,Point b) {return MobGeometry.hit(m,p,a,b,ORIGIN,1);}
    private static boolean solid(int d,boolean wall,boolean open,int x,int y,int z) {
        return GateGeometry.boxes(d,wall,open).stream().anyMatch(b->x>=b.minX()&&x<b.maxX()&&
            y>=b.minY()&&y<b.maxY()&&z>=b.minZ()&&z<b.maxZ());
    }
    private static void check(boolean ok,String name) {if(!ok) throw new AssertionError(name);}
}
