package io.github.whileaway.core;
import static io.github.whileaway.core.MusterEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class MusterEchoLogicTest {
    @Test void everyTickHasExactlyTheAuthoredCue(){
        for(int n=1;n<=TOTAL;n++){
            var expected=switch(n){
                case FIRST->Cue.FIRST;case MID->Cue.MID;case FAR->Cue.FAR;
                case REPLY->Cue.REPLY;case RETURN->Cue.RETURN;case SILENCE->Cue.SILENCE;
                case TOTAL->Cue.COMPLETE;default->Cue.NONE;
            };
            assertEquals(expected,step(100,99+n,100+n,true));
        }
    }
    @Test void rejectsSkippedTicksRollbackAndInvalidContext(){
        assertEquals(Cue.NONE,step(100,100,100,true));
        assertEquals(Cue.CANCEL,step(100,100,102,true));
        assertEquals(Cue.CANCEL,step(100,100,101,false));
        assertEquals(Cue.CANCEL,step(100,100,99,true));
        assertEquals(Cue.CANCEL,step(100,100+TOTAL,101+TOTAL,true));
    }
    @Test void retryAndOverflow(){
        assertTrue(canStart(0,-1));assertFalse(canStart(1199,0));assertTrue(canStart(1200,0));
        assertFalse(canStart(0,1));assertFalse(canStart(0,-2));assertFalse(canStart(Long.MAX_VALUE,-1));
    }
}
