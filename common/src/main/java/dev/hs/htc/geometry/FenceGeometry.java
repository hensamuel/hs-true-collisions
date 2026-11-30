package dev.hs.htc.geometry;

import java.util.ArrayList;
import java.util.List;

/** Coordenadas locais do bloco em dezesseis avos, independentes do Minecraft. */
public final class FenceGeometry {
    public static final int NORTH = 1, EAST = 2, SOUTH = 4, WEST = 8;
    public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public Box {
            if (minX < 0 || minY < 0 || minZ < 0 || maxX > 16 || maxY > 16 || maxZ > 16
                    || minX >= maxX || minY >= maxY || minZ >= maxZ) {
                throw new IllegalArgumentException("Caixa inválida");
            }
        }
    }
    private static final List<List<Box>> CACHE = createCache();
    private FenceGeometry() {}
    public static List<Box> boxes(int mask) {
        if (mask < 0 || mask > 15) throw new IllegalArgumentException("Máscara inválida");
        return CACHE.get(mask);
    }
    private static List<List<Box>> createCache() {
        var cache = new ArrayList<List<Box>>(16);
        for (int mask = 0; mask < 16; mask++) {
            var boxes = new ArrayList<Box>(9);
            boxes.add(new Box(6, 0, 6, 10, 16, 10));
            for (int y : new int[]{6, 12}) {
                if ((mask & NORTH) != 0) boxes.add(new Box(7,y,0,9,y+3,9));
                if ((mask & EAST) != 0) boxes.add(new Box(7,y,7,16,y+3,9));
                if ((mask & SOUTH) != 0) boxes.add(new Box(7,y,7,9,y+3,16));
                if ((mask & WEST) != 0) boxes.add(new Box(0,y,7,9,y+3,9));
            }
            cache.add(List.copyOf(boxes));
        }
        return List.copyOf(cache);
    }
}
