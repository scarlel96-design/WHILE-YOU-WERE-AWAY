package io.github.whileaway.core;
import static io.github.whileaway.core.ShadowTraceLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class ShadowTraceLogicTest {
    @Test void continuousGazeAndFinitePresentation(){
        var s=begin(0);
        for(int n=1;n<16;n++)s=step(s,n,true,true).state();
        assertEquals(15,s.streak());
        s=step(s,16,true,false).state();assertEquals(0,s.streak());
        for(int n=17;n<32;n++)s=step(s,n,true,true).state();
        var r=step(s,32,true,true);assertEquals(Cue.SHOW,r.cue());s=r.state();
        for(int n=33;n<=92;n++){
            r=step(s,n,true,false);s=r.state();
            assertEquals(n==72?Cue.HIDE:n==92?Cue.COMPLETE:Cue.NONE,r.cue());
        }
    }
    @Test void timeoutCancellationAndDuplicate(){
        var s=begin(0);
        assertEquals(Cue.NONE,step(s,0,true,true).cue());
        assertEquals(Cue.CANCEL,step(s,2,true,true).cue());
        assertEquals(Cue.CANCEL,step(s,1,false,true).cue());
        for(int n=1;n<=WAIT;n++)s=step(s,n,true,false).state();
        assertEquals(Cue.CANCEL,step(s,WAIT+1,true,true).cue());
    }
    @Test void boundedOfferAndRecord(){
        assertTrue(canStart(0,-1));assertTrue(canStart(RETRY,0));assertFalse(canStart(RETRY-1,0));
        assertFalse(canStart(Long.MAX_VALUE,-1));
        assertTrue(recordWindow(1200,0));assertFalse(recordWindow(1201,0));assertFalse(recordWindow(0,1));
    }
}
