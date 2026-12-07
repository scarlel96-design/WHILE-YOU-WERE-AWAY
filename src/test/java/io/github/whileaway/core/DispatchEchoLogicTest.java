package io.github.whileaway.core;

import static io.github.whileaway.core.DispatchEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class DispatchEchoLogicTest {
    @Test void everyCueOccursOnceAndCompletionRequiresContinuousTicks(){
        var cues=new java.util.ArrayList<Cue>();
        long start=100;
        for(long t=start+1;t<=start+TOTAL;t++){
            var cue=step(start,t-1,t,true);
            if(cue!=Cue.NONE)cues.add(cue);
            assertEquals(Cue.NONE,step(start,t,t,true));
        }
        assertEquals(java.util.List.of(Cue.REPLY,Cue.ABSENT,Cue.RECOVERY,Cue.COMPLETE),cues);
        assertEquals(Cue.CANCEL,step(start,start+TOTAL-2,start+TOTAL,true));
        assertEquals(Cue.CANCEL,step(start,start+TOTAL,start+TOTAL+1,true));
    }
    @Test void refusalAndCooldownAreFailClosed(){
        assertEquals(Cue.CANCEL,step(100,139,140,false));
        assertEquals(Cue.CANCEL,step(100,100,99,true));
        assertEquals(Cue.CANCEL,step(100,99,100,true));
        assertFalse(canStart(-1,-1));
        assertFalse(canStart(99,100));
        assertFalse(canStart(6099,100));
        assertTrue(canStart(6100,100));
        assertFalse(canStart(Long.MAX_VALUE,-1));
    }
}
