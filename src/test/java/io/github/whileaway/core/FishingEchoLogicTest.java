package io.github.whileaway.core;
import static io.github.whileaway.core.FishingEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class FishingEchoLogicTest {
    @Test void exactDwellAndNewCastReset(){
        Wait w=null;
        for(int n=0;n<=DWELL;n+=SAMPLE){
            w=sample(w,n,true);
            assertEquals(n>=DWELL,ready(w));
        }
        assertFalse(ready(sample(w,DWELL+SAMPLE,false)));
        assertFalse(ready(sample(w,DWELL+2*SAMPLE,true)));
        assertFalse(ready(sample(w,0,true)));
    }
    @Test void boundedClockAndCooldown(){
        assertTrue(dusk(11500));assertTrue(dusk(22000));assertFalse(dusk(11499));assertFalse(dusk(22001));
        assertTrue(canStart(0,-1));assertFalse(canStart(RETRY-1,0));assertTrue(canStart(RETRY,0));
        assertFalse(canStart(Long.MAX_VALUE,-1));assertFalse(canStart(0,1));assertFalse(canStart(0,-2));
        assertNull(sample(null,-1,true));
    }
    @Test void directions(){
        assertEquals(0,forward(0,6));assertEquals(1,forward(-6,0));
        assertEquals(2,forward(0,-6));assertEquals(3,forward(6,0));assertEquals(-1,forward(0,0));
    }
    @Test void finiteCueSequence(){
        for(int n=1;n<=TOTAL;n++){
            var expected=switch(n){case FIRST->Cue.LINE;case FULL->Cue.WRONG;case FADE->Cue.FADE;case TOTAL->Cue.COMPLETE;default->Cue.NONE;};
            assertEquals(expected,step(100,99+n,100+n,true));
        }
        assertEquals(Cue.CANCEL,step(100,100,102,true));
        assertEquals(Cue.CANCEL,step(100,100,101,false));
        assertEquals(Cue.CANCEL,step(100,100,99,true));
        assertEquals(Cue.NONE,step(100,100,100,true));
    }
    @Test void boundedSymmetricTrace(){
        int pulses=0,particles=0;
        for(int n=0;n<=TOTAL;n++){
            int e=extent(n);assertTrue(e>=-1&&e<=3);
            if(e>=0){pulses++;particles+=3*(2*e+1);assertTrue(n>=FIRST&&n<=LAST_PULSE);}
        }
        assertEquals(19,pulses);assertTrue(particles<=399);
        assertEquals(0,extent(FIRST));assertEquals(3,extent(FULL));
        assertEquals(0,extent(LAST_PULSE));assertEquals(-1,extent(LAST_PULSE+1));
    }
}
