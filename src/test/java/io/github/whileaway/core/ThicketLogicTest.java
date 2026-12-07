package io.github.whileaway.core;

import static io.github.whileaway.core.ThicketLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ThicketLogicTest {
    @Test void warningThenOneStrike(){
        var s=initial();
        for(int n=0;n<40;n++)s=step(s,n,true,true,false,true).state();
        var r=step(s,40,true,true,false,true);assertEquals(Cue.WINDUP,r.cue());s=r.state();
        for(int n=41;n<64;n++){r=step(s,n,true,true,false,true);assertEquals(Cue.NONE,r.cue());s=r.state();}
        r=step(s,64,true,true,false,true);assertEquals(Cue.HIT,r.cue());
        assertEquals(Cue.NONE,step(r.state(),65,true,true,false,true).cue());
    }
    @Test void quietInterruptsAndEvades(){
        var s=initial();for(int n=0;n<=40;n++)s=step(s,n,true,true,false,true).state();
        var r=step(s,41,true,true,true,true);assertEquals(Phase.LISTEN,r.state().phase());s=r.state();
        for(int n=42;n<80;n++)s=step(s,n,true,true,true,true).state();
        assertEquals(Cue.EVADE,step(s,80,true,true,true,true).cue());
    }
    @Test void lossOfSightAndInvalidity(){
        var s=initial();for(int n=0;n<59;n++)s=step(s,n,true,false,false,false).state();
        assertEquals(Cue.EVADE,step(s,59,true,false,false,false).cue());
        assertEquals(Cue.END,step(initial(),2,true,true,false,true).cue());
        assertEquals(Cue.END,step(initial(),0,false,true,false,true).cue());
        assertTrue(armed(320,100));assertFalse(armed(319,100));
        assertTrue(armed(1000,100));assertTrue(expired(1001,100));assertTrue(expired(99,100));
    }
}
