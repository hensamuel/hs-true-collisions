package dev.hs.htc.geometry;

import java.util.ArrayList;
import java.util.List;

/** Portão fechado: caixas do modelo, em unidades de 1/16 de bloco. */
public final class GateGeometry {
    private GateGeometry() {}
    private static final List<FenceGeometry.Box> BASE = List.of(
        new FenceGeometry.Box(0,5,7,2,16,9),
        new FenceGeometry.Box(14,5,7,16,16,9),
        new FenceGeometry.Box(6,6,7,10,15,9),
        new FenceGeometry.Box(2,6,7,14,9,9),
        new FenceGeometry.Box(2,12,7,14,15,9));
    private static final List<List<FenceGeometry.Box>> CACHE = build();
    private static List<List<FenceGeometry.Box>> build() {
        var result = new ArrayList<List<FenceGeometry.Box>>();
        for (int i=0; i<4; i++) {
            int shift=(i&2)!=0 ? 3 : 0;
            var boxes=new ArrayList<FenceGeometry.Box>();
            for (var b: BASE) {
                var box=new FenceGeometry.Box(b.minX(),b.minY()-shift,b.minZ(),
                    b.maxX(),b.maxY()-shift,b.maxZ());
                boxes.add((i&1)==0 ? box : new FenceGeometry.Box(
                    box.minZ(),box.minY(),16-box.maxX(),
                    box.maxZ(),box.maxY(),16-box.minX()));
            }
            result.add(List.copyOf(boxes));
        }
        return List.copyOf(result);
    }
    public static List<FenceGeometry.Box> boxes(boolean axisX, boolean inWall) {
        return CACHE.get((axisX?1:0)|(inWall?2:0));
    }
}
