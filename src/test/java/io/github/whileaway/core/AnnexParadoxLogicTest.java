package io.github.whileaway.core;

import static io.github.whileaway.core.AnnexParadoxLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AnnexParadoxLogicTest {
    private State repeat(State s,Gaze gaze,int ticks){
        for(int i=0;i<ticks;i++)s=tick(s,true,gaze);
        return s;
    }
    @Test void onlySustainedObservationAndLookAwayTransferTheSilhouette(){
        var s=repeat(initial(),Gaze.LEFT,11);
        assertEquals(Phase.FIRST,s.phase());
        s=tick(s,true,Gaze.BLOCKED);
        s=repeat(s,Gaze.LEFT,12);
        assertEquals(Phase.FIRST_SEEN,s.phase());
        s=repeat(s,Gaze.RIGHT,10);
        assertEquals(0,booth(s));
        s=repeat(s,Gaze.NEITHER,9);
        assertEquals(0,booth(s));
        s=tick(s,true,Gaze.BLOCKED);
        s=repeat(s,Gaze.NEITHER,10);
        assertEquals(1,booth(s));
        s=repeat(s,Gaze.RIGHT,12);
        assertEquals(Phase.SECOND_SEEN,s.phase());
        s=repeat(s,Gaze.NEITHER,10);
        assertEquals(Phase.END,s.phase());
        assertEquals(-1,booth(s));
        assertEquals(s,tick(s,true,Gaze.LEFT));
    }
    @Test void invalidContextAndTimeLimitEndWithoutRearm(){
        for(var s:new State[]{initial(),repeat(initial(),Gaze.LEFT,12),
                repeat(repeat(initial(),Gaze.LEFT,12),Gaze.NEITHER,10)}){
            assertEquals(Phase.END,tick(s,false,Gaze.NEITHER).phase());
        }
        var s=repeat(initial(),Gaze.BLOCKED,LIMIT-1);
        assertEquals(Phase.FIRST,s.phase());
        assertEquals(Phase.END,tick(s,true,Gaze.LEFT).phase());
    }
    @Test void cooldownRejectsRepeatAndClockRollback(){
        assertTrue(canOffer(0,-1));
        assertFalse(canOffer(99,100));
        assertFalse(canOffer(100,100));
        assertFalse(canOffer(100+COOLDOWN-1,100));
        assertTrue(canOffer(100+COOLDOWN,100));
    }
}
