package io.github.whileaway.core;

import static io.github.whileaway.core.EncounterTempo.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class EncounterTempoTest {
    @Test void everyOrderedPairRespectsActiveAndRestBoundaries(){
        for(var first:Kind.values())for(var second:Kind.values()){
            var w=claim(null,first,100);
            assertNotNull(w);
            assertTrue(active(w,first,100));
            assertTrue(active(w,first,w.activeUntil()-1));
            assertFalse(active(w,first,w.activeUntil()));
            assertNull(claim(w,second,w.activeUntil()-1));
            assertNull(claim(w,second,w.activeUntil()));
            assertNull(claim(w,second,w.restUntil()-1));
            assertNotNull(claim(w,second,w.restUntil()));
            if(first!=second)assertFalse(active(w,second,100));
            assertEquals(REST,w.restUntil()-w.activeUntil());
        }
    }
    @Test void rollbackAndOverflowFailClosed(){
        assertNull(claim(null,Kind.HALL,-1));
        assertNull(claim(null,null,0));
        assertNull(claim(null,Kind.HALL,Long.MAX_VALUE));
        var w=claim(null,Kind.HORIZON,100);
        assertTrue(blocked(w,99));
        assertFalse(active(w,Kind.HORIZON,99));
        assertNull(claim(w,Kind.LISTENER,99));
        assertFalse(blocked(null,0));
    }
    @Test void reservationDurationsCoverTheUnderlyingEvents(){
        assertTrue(Kind.HALL.duration>=HallEchoLogic.VISIT_LIMIT+HallEchoLogic.ACTIVE_TICKS);
        assertTrue(Kind.HORIZON.duration>=HorizonEventLogic.TOTAL);
        assertTrue(Kind.LISTENER.duration>=ListenerLogic.LIFE);
        assertTrue(Kind.ANNEX.duration>=AnnexParadoxLogic.LIMIT);
        assertEquals(60,Kind.TRACE.duration);
        assertTrue(Kind.DEEP_ECHO.duration>=DeepEchoLogic.LIMIT);
        assertTrue(Kind.EXCAVATION.duration>=ExcavationCartLogic.LIMIT);
        assertTrue(Kind.UMBRA.duration>=UmbraLogic.LIFE);
        assertTrue(Kind.DISPATCH.duration>DispatchEchoLogic.TOTAL);
        assertTrue(Kind.COLLAPSE.duration>CollapseLogic.TOTAL);
        assertTrue(Kind.COLLAPSE_RETURN.duration>CollapseReturnLogic.TOTAL);
        assertTrue(Kind.AFTERIMAGE.duration>=AfterimageLogic.LIFE);
        assertTrue(Kind.EMPTY_TRAIN.duration>EmptyTrainLogic.TOTAL);
        assertTrue(Kind.WEATHER.duration>WeatherAnomalyLogic.TOTAL);
        assertTrue(Kind.BACKFLOW.duration>BackflowLogic.TOTAL);
        assertTrue(Kind.FOREST_ECHO.duration>ForestEchoLogic.TOTAL);
        assertTrue(Kind.THICKET.duration>ThicketLogic.LIFE);
        assertTrue(Kind.THRESHOLD.duration>ThresholdLogic.TOTAL);
        assertTrue(Kind.HOME_ECHO.duration>HomeEchoLogic.TOTAL);
        assertTrue(Kind.MEMORY_FRAGMENT.duration>MemoryFragmentLogic.TOTAL);
        assertTrue(Kind.WALL_TRACE.duration>ShadowTraceLogic.TOTAL);
        assertTrue(Kind.SUPPER.duration>SupperEchoLogic.TOTAL);
        assertTrue(Kind.MUSTER.duration>MusterEchoLogic.TOTAL);
        assertTrue(Kind.TRANSFER.duration>TransferEchoLogic.TOTAL);
        assertTrue(Kind.FISHING.duration>FishingEchoLogic.TOTAL);
        assertTrue(Kind.SILTJAW.duration>SiltjawLogic.LIFE);
    }
}
