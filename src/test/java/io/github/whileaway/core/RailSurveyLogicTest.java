package io.github.whileaway.core;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class RailSurveyLogicTest {
    @Test
    void identifiesOnlyOriginalOfficeSign() {
        assertEquals(RailSurveyLogic.Observation.SIGNAL_OFFICE,
            RailSurveyLogic.identify(List.of("S-04", "구내 신호표", "저녁 순회", "복귀 확인")));
        assertEquals(RailSurveyLogic.Observation.NONE,
            RailSurveyLogic.identify(List.of("S-05", "구내 신호표", "저녁 순회", "복귀 확인")));
    }

    @Test
    void identifiesOriginalPassageButDoesNotExplainDiscrepancy() {
        assertEquals(RailSurveyLogic.Observation.MAINTENANCE_PASSAGE,
            RailSurveyLogic.identify(List.of("S-04", "정비 통로", "외측 보수 17", "내측 각인 16")));
        assertEquals(RailSurveyLogic.Observation.NONE,
            RailSurveyLogic.identify(List.of("S-04", "정비 통로", "외측 보수 16", "내측 각인 17")));
    }

    @Test
    void ignoresIncompleteAndUnrelatedSigns() {
        assertEquals(RailSurveyLogic.Observation.NONE, RailSurveyLogic.identify(null));
        assertEquals(RailSurveyLogic.Observation.NONE, RailSurveyLogic.identify(List.of()));
        assertEquals(RailSurveyLogic.Observation.NONE, RailSurveyLogic.identify(
            List.of("S-04", "정비 통로", "외측 보수 17", "바뀐 표식")));
    }

    @Test
    void recordingIsMonotonicIdempotentAndDoesNotAddUnknownFlags() {
        int office = RailSurveyLogic.record(0, RailSurveyLogic.Observation.SIGNAL_OFFICE);
        int passage = RailSurveyLogic.record(office, RailSurveyLogic.Observation.MAINTENANCE_PASSAGE);
        assertEquals(RailSurveyLogic.OFFICE_FLAG, office);
        assertTrue(RailSurveyLogic.complete(passage));
        assertEquals(passage, RailSurveyLogic.record(passage, RailSurveyLogic.Observation.SIGNAL_OFFICE));
        assertEquals(passage, RailSurveyLogic.record(0x8000 | passage, RailSurveyLogic.Observation.NONE));
        assertFalse(RailSurveyLogic.complete(office));
    }

    @Test
    void reportsEightDirectionsAndCurrentLocation() {
        assertEquals("east", RailSurveyLogic.direction(10, 0));
        assertEquals("southeast", RailSurveyLogic.direction(10, 10));
        assertEquals("south", RailSurveyLogic.direction(0, 10));
        assertEquals("southwest", RailSurveyLogic.direction(-10, 10));
        assertEquals("west", RailSurveyLogic.direction(-10, 0));
        assertEquals("northwest", RailSurveyLogic.direction(-10, -10));
        assertEquals("north", RailSurveyLogic.direction(0, -10));
        assertEquals("northeast", RailSurveyLogic.direction(10, -10));
        assertEquals("here", RailSurveyLogic.direction(0, 0));
    }

    @Test
    void rangeBoundariesDoNotGiveExactCoordinates() {
        assertEquals("near", RailSurveyLogic.range(47L * 47L));
        assertEquals("middle", RailSurveyLogic.range(48L * 48L));
        assertEquals("middle", RailSurveyLogic.range(111L * 111L));
        assertEquals("faint", RailSurveyLogic.range(112L * 112L));
    }

    @Test
    void lampReadingsAreIndependentMonotonicAndOrderIndependent() {
        var office = RailSurveyLogic.Observation.SIGNAL_OFFICE;
        var passage = RailSurveyLogic.Observation.MAINTENANCE_PASSAGE;
        int mask = RailSurveyLogic.recordLamp(0, passage, true);
        assertEquals(8, mask);
        assertEquals("on", RailSurveyLogic.lampStatus(mask, passage));
        assertEquals("none", RailSurveyLogic.lampStatus(mask, office));
        mask = RailSurveyLogic.recordLamp(mask, office, false);
        assertEquals("off", RailSurveyLogic.lampStatus(mask, office));
        assertEquals(mask, RailSurveyLogic.recordLamp(mask, office, false));
        mask = RailSurveyLogic.recordLamp(mask, passage, false);
        assertFalse(RailSurveyLogic.lampsCompared(mask));
        mask = RailSurveyLogic.recordLamp(mask, office, true);
        assertTrue(RailSurveyLogic.lampsCompared(mask));
        assertEquals("both", RailSurveyLogic.lampStatus(mask, office));
        assertEquals("both", RailSurveyLogic.lampStatus(mask, passage));
        assertEquals(15, RailSurveyLogic.recordLamp(0x8000 | mask,
                RailSurveyLogic.Observation.NONE, false));
        assertFalse(RailSurveyLogic.lampsCompared(0x8000));
    }

    @Test
    void passageEchoOnlyOnOneNewContrastingReading() {
        var passage = RailSurveyLogic.Observation.MAINTENANCE_PASSAGE;
        for (int before = 0; before < 16; before++) {
            for (int after = 0; after < 16; after++) {
                for (var site : RailSurveyLogic.Observation.values()) {
                    boolean expected = site == passage
                            && ((before & 12) == 4 || (before & 12) == 8)
                            && after == (before | 12);
                    assertEquals(expected, RailSurveyLogic.passageEcho(before, after, site),
                            "before=" + before + " after=" + after + " site=" + site);
                }
            }
        }
    }
}
