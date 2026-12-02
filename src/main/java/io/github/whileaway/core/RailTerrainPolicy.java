package io.github.whileaway.core;

import java.util.Objects;
import java.util.function.IntBinaryOperator;

/**
 * Pure, bounded terrain classification for optional rail-site structures.
 * This policy does not load chunks, place blocks, or change saved data.
 */
public final class RailTerrainPolicy {
    public static final int MAX_SPAN = 32;
    public static final int GRID_SIDE = 5;
    public static final int MAX_RELIEF = 2;

    private RailTerrainPolicy() {}

    public enum Outcome {
        ACCEPTED,
        FOOTPRINT_REJECTED,
        HEIGHTMAP_MISMATCH,
        RELIEF_REJECTED
    }

    /** A sample is one paired surface and ocean-floor height query. */
    public record Assessment(Outcome outcome, int samplesChecked) {
        public boolean accepted() {
            return outcome == Outcome.ACCEPTED;
        }
    }

    /**
     * Apply the existing V2-03 filter without changing its threshold or sample order.
     * A heightmap mismatch is not proof that a candidate contains water.
     */
    public static Assessment assess(
            int minX, int minZ, int spanX, int spanZ,
            IntBinaryOperator surface, IntBinaryOperator oceanFloor) {
        Objects.requireNonNull(surface, "surface");
        Objects.requireNonNull(oceanFloor, "oceanFloor");
        if (spanX < 1 || spanZ < 1 || spanX > MAX_SPAN || spanZ > MAX_SPAN) {
            return new Assessment(Outcome.FOOTPRINT_REJECTED, 0);
        }

        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        int checked = 0;
        for (int ix = 0; ix < GRID_SIDE; ix++) {
            for (int iz = 0; iz < GRID_SIDE; iz++) {
                int x = minX + ix * (spanX - 1) / (GRID_SIDE - 1);
                int z = minZ + iz * (spanZ - 1) / (GRID_SIDE - 1);
                int surfaceY = surface.applyAsInt(x, z);
                int floorY = oceanFloor.applyAsInt(x, z);
                checked++;
                if (surfaceY != floorY) {
                    return new Assessment(Outcome.HEIGHTMAP_MISMATCH, checked);
                }

                low = Math.min(low, surfaceY);
                high = Math.max(high, surfaceY);
                if (high - low > MAX_RELIEF) {
                    return new Assessment(Outcome.RELIEF_REJECTED, checked);
                }
            }
        }
        return new Assessment(Outcome.ACCEPTED, checked);
    }
}
