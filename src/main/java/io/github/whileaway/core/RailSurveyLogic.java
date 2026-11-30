package io.github.whileaway.core;

import java.util.List;

/** Pure observation and direction rules. No world, player or save access. */
public final class RailSurveyLogic {
    public enum Observation { NONE, SIGNAL_OFFICE, MAINTENANCE_PASSAGE }

    public static final int OFFICE_FLAG = 1;
    public static final int PASSAGE_FLAG = 2;
    public static final int COMPLETE_MASK = OFFICE_FLAG | PASSAGE_FLAG;

    private static final String[] DIRECTIONS = {
        "east", "southeast", "south", "southwest",
        "west", "northwest", "north", "northeast"
    };

    private RailSurveyLogic() {}

    /** Read observed text only. Never infer a story cause from a damaged sign. */
    public static Observation identify(List<String> lines) {
        if (lines == null || lines.size() != 4 || !"S-04".equals(lines.get(0))) {
            return Observation.NONE;
        }
        if ("구내 신호표".equals(lines.get(1))
                && "저녁 순회".equals(lines.get(2))
                && "복귀 확인".equals(lines.get(3))) {
            return Observation.SIGNAL_OFFICE;
        }
        if ("정비 통로".equals(lines.get(1))
                && "외측 보수 17".equals(lines.get(2))
                && "내측 각인 16".equals(lines.get(3))) {
            return Observation.MAINTENANCE_PASSAGE;
        }
        return Observation.NONE;
    }

    public static int flag(Observation observation) {
        return switch (observation) {
            case SIGNAL_OFFICE -> OFFICE_FLAG;
            case MAINTENANCE_PASSAGE -> PASSAGE_FLAG;
            case NONE -> 0;
        };
    }

    /** Preserve existing notebook facts. Unknown bits do not grant progress. */
    public static int record(int oldMask, Observation observation) {
        return (oldMask | flag(observation)) & COMPLETE_MASK;
    }

    public static boolean complete(int mask) {
        return (mask & COMPLETE_MASK) == COMPLETE_MASK;
    }

    /** Eight horizontal sectors. This is a direction hint, not GPS. */
    public static String direction(int dx, int dz) {
        if (dx == 0 && dz == 0) return "here";
        double angle = Math.atan2((double) dz, (double) dx);
        int sector = (int) Math.floor(angle / (Math.PI / 4.0) + 0.5);
        return DIRECTIONS[Math.floorMod(sector, DIRECTIONS.length)];
    }

    /** Distance bands use horizontal distance in blocks. */
    public static String range(long squareDistance) {
        if (squareDistance < 48L * 48L) return "near";
        if (squareDistance < 112L * 112L) return "middle";
        return "faint";
    }
}
