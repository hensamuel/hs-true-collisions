package dev.hs.htc.geometry;

public final class FenceGeometryTest {
    public static void main(String[] args) {
        for (int mask = 0; mask < 16; mask++) {
            var boxes = FenceGeometry.boxes(mask);
            check(boxes.size() == 1 + 2 * Integer.bitCount(mask));
            check(boxes == FenceGeometry.boxes(mask));
            check(boxes.stream().allMatch(b -> b.maxY() <= 16));
            check(boxes.stream().noneMatch(b -> b.minY() <= 10 && b.maxY() > 10
                    && (b.minX() == 0 || b.minZ() == 0 || b.maxX() == 16 || b.maxZ() == 16)));
            check(boxes.stream().anyMatch(b -> b.minZ() == 0) == ((mask & 1) != 0));
            check(boxes.stream().anyMatch(b -> b.maxX() == 16) == ((mask & 2) != 0));
            check(boxes.stream().anyMatch(b -> b.maxZ() == 16) == ((mask & 4) != 0));
            check(boxes.stream().anyMatch(b -> b.minX() == 0) == ((mask & 8) != 0));
        }
        System.out.println("HTC: 16 estados de cerca validados.");
    }
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Geometria inconsistente");
    }
}
