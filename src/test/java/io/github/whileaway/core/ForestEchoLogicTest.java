package io.github.whileaway.core;

import static io.github.whileaway.core.ForestEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ForestEchoLogicTest {
    @Test void walkThenStop(){
        var w=empty();
        for(int n=0;n<12;n++){assertFalse(ready(w));w=sample(w,1.5,true);}
        w=sample(w,.1,true);assertFalse(ready(w));
        w=sample(w,1,true);assertFalse(ready(w));
        w=sample(w,.1,true);w=sample(w,0,true);assertTrue(ready(w));
    }
    @Test void movementAndTimeBoundaries(){
        var w=new Walk(12,0,8);
        assertEquals(empty(),sample(w,0,true));
        assertEquals(empty(),sample(new Walk(5,0,0),5,true));
        assertEquals(empty(),sample(new Walk(5,0,0),Double.NaN,true));
        assertEquals(empty(),sample(new Walk(12,1,1),0,false));
        assertTrue(dusk(11500));assertTrue(dusk(40000));assertFalse(dusk(16001));
        assertTrue(canStart(7200,0));assertFalse(canStart(7199,0));assertFalse(canStart(Long.MAX_VALUE,-1));
    }
    @Test void exactTimelineAndCancellation(){
        for(int n=1;n<=TOTAL;n++)
            assertEquals(n==FIRST?Cue.FIRST:n==SECOND?Cue.SECOND:n==APPEAR?Cue.APPEAR:n==HIDE?Cue.HIDE:n==TOTAL?Cue.COMPLETE:Cue.NONE,
                    step(100,99+n,100+n,true));
        assertEquals(Cue.NONE,step(100,100,100,true));
        assertEquals(Cue.CANCEL,step(100,100,102,true));
        assertEquals(Cue.CANCEL,step(100,100,101,false));
    }
}
