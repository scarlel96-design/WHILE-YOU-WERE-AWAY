package io.github.whileaway.core;
import static io.github.whileaway.core.SupperEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class SupperEchoLogicTest {
    @Test void timeline(){
        for(int n=1;n<=TOTAL;n++)assertEquals(n==SHOW?Cue.SHOW:n==TABLE?Cue.TABLE:n==SIGNAL?Cue.SIGNAL:
                n==CLOSE?Cue.CLOSE:n==TOTAL?Cue.COMPLETE:Cue.NONE,step(100,99+n,100+n,true));
    }
    @Test void cancellation(){
        assertEquals(Cue.NONE,step(100,100,100,true));
        assertEquals(Cue.CANCEL,step(100,100,102,true));
        assertEquals(Cue.CANCEL,step(100,100,101,false));
        assertEquals(Cue.CANCEL,step(100,100,99,true));
    }
    @Test void cooldown(){
        assertTrue(canStart(0,-1));assertFalse(canStart(1199,0));assertTrue(canStart(1200,0));
        assertFalse(canStart(0,1));assertFalse(canStart(Long.MAX_VALUE,-1));
    }
}
