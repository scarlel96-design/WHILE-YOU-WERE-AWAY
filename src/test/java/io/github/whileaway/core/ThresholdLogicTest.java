package io.github.whileaway.core;

import static io.github.whileaway.core.ThresholdLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ThresholdLogicTest {
    @Test void requireTwoActualReturns(){
        var h=empty();
        for(int n=0;n<100;n++)h=sample(h,0,true);
        assertFalse(ready(h));assertEquals(0,h.returns());
        for(int visit=1;visit<=2;visit++){
            h=sample(h,1024,false);assertTrue(h.departed());
            for(int n=0;n<DWELL-1;n++)h=sample(h,0,true);
            assertEquals(visit-1,h.returns());
            h=sample(h,0,true);assertEquals(visit,h.returns());
        }
        assertTrue(ready(h));
    }
    @Test void interruptedReturnAndInvalidInput(){
        var h=new Habit(0,DWELL,false);
        h=sample(h,1024,false);h=sample(h,0,true);h=sample(h,0,false);
        assertEquals(0,h.dwell());assertTrue(h.departed());
        assertEquals(empty(),sample(h,Double.NaN,true));
        assertTrue(night(12500));assertFalse(night(21001));
        assertTrue(canStart(RETRY,0));assertFalse(canStart(RETRY-1,0));
        assertFalse(canStart(Long.MAX_VALUE,-1));
    }
    @Test void exactTimelineAndCancellation(){
        for(int n=1;n<=TOTAL;n++)assertEquals(n==FIRST?Cue.KNOCK:n==SECOND?Cue.INSIDE:n==TOTAL?Cue.COMPLETE:Cue.NONE,
                step(100,99+n,100+n,true));
        assertEquals(Cue.CANCEL,step(100,100,101,false));
        assertEquals(Cue.CANCEL,step(100,100,102,true));
        assertEquals(Cue.NONE,step(100,100,100,true));
    }
}
