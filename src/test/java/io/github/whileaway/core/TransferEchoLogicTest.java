package io.github.whileaway.core;
import static io.github.whileaway.core.TransferEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class TransferEchoLogicTest {
    @Test void everyTickHasOneDefinedCue(){
        for(int n=1;n<=TOTAL;n++){
            var expected=switch(n){
                case SHOW->Cue.SHOW;case RISE->Cue.RISE;case REPLY->Cue.REPLY;
                case FALL->Cue.FALL;case HIDE->Cue.HIDE;case TOTAL->Cue.COMPLETE;default->Cue.NONE;
            };
            assertEquals(expected,step(100,99+n,100+n,true));
        }
    }
    @Test void invalidContextAndSkippedTickCancel(){
        assertEquals(Cue.NONE,step(100,100,100,true));
        assertEquals(Cue.CANCEL,step(100,100,102,true));
        assertEquals(Cue.CANCEL,step(100,100,99,true));
        assertEquals(Cue.CANCEL,step(100,100,101,false));
        assertEquals(Cue.CANCEL,step(100,100+TOTAL,101+TOTAL,true));
    }
    @Test void retryAndOverflow(){
        assertTrue(canStart(0,-1));assertFalse(canStart(1199,0));assertTrue(canStart(1200,0));
        assertFalse(canStart(0,-2));assertFalse(canStart(0,1));assertFalse(canStart(Long.MAX_VALUE,-1));
    }
    @Test void phaseOrder(){
        for(int before=-1;before<=4;before++)for(int next=-1;next<=4;next++)
            assertEquals(before>=0&&before<=2&&next==before+1,accepts(before,next));
    }
}
