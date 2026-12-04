package dev.hs.htc.geometry;

import java.util.ArrayList;
import java.util.List;

/** Portões: coordenadas locais em 1/16 de bloco; sul é a orientação base. */
public final class GateGeometry {
    private GateGeometry() {}
    private static final List<FenceGeometry.Box> CLOSED = List.of(
        box(0,5,7,2,16,9),box(14,5,7,16,16,9),
        box(6,6,7,10,15,9),box(2,6,7,14,9,9),box(2,12,7,14,15,9));
    private static final List<FenceGeometry.Box> OPEN = List.of(
        box(0,5,7,2,16,9),box(14,5,7,16,16,9),
        box(0,6,13,2,15,15),box(14,6,13,16,15,15),
        box(0,6,9,2,9,13),box(0,12,9,2,15,13),
        box(14,6,9,16,9,13),box(14,12,9,16,15,13));
    private static final List<List<FenceGeometry.Box>> CACHE=build();
    private static FenceGeometry.Box box(int x,int y,int z,int X,int Y,int Z) {
        return new FenceGeometry.Box(x,y,z,X,Y,Z);
    }
    private static FenceGeometry.Box turn(FenceGeometry.Box b) {
        return box(16-b.maxZ(),b.minY(),b.minX(),16-b.minZ(),b.maxY(),b.maxX());
    }
    private static List<List<FenceGeometry.Box>> build() {
        var result=new ArrayList<List<FenceGeometry.Box>>(16);
        for(int i=0;i<16;i++) {
            var boxes=new ArrayList<FenceGeometry.Box>();
            int shift=(i&4)!=0?3:0;
            for(var b:((i&8)!=0?OPEN:CLOSED)) {
                var shape=box(b.minX(),b.minY()-shift,b.minZ(),b.maxX(),b.maxY()-shift,b.maxZ());
                for(int turn=0;turn<(i&3);turn++) shape=turn(shape);
                boxes.add(shape);
            }
            result.add(List.copyOf(boxes));
        }
        return List.copyOf(result);
    }
    /** south=0, west=1, north=2, east=3. */
    public static List<FenceGeometry.Box> boxes(int facing,boolean inWall,boolean open) {
        if(facing<0 || facing>3) throw new IllegalArgumentException("Direção inválida");
        return CACHE.get(facing|(inWall?4:0)|(open?8:0));
    }
    /** Colisão de movimento independente da seleção. Portão aberto não ocupa espaço físico. */
    public static List<FenceGeometry.Box> collisionBoxes(int facing,boolean inWall,boolean open) {
        var outline=boxes(facing,inWall,open);
        return open?List.of():outline;
    }
    // Compatibilidade com o teste anterior de portões fechados.
    public static List<FenceGeometry.Box> boxes(boolean axisX,boolean inWall) {
        return boxes(axisX?1:0,inWall,false);
    }
}
