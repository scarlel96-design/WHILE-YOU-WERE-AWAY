package io.github.whileaway.core;
import static io.github.whileaway.core.WeatherAnomalyLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class WeatherAnomalyLogicTest {
    @Test void exactTimelineAndBoundedPulses(){
        var cues=new java.util.ArrayList<Cue>();int pulses=0;
        for(long age=1;age<=TOTAL;age++){
            var c=step(100,99+age,100+age,true);
            if(c!=Cue.NONE)cues.add(c);
            if(pulse(age)){
                pulses++;assertTrue(height(age)>=.3&&height(age)<=2.5);
            }
            assertEquals(Cue.NONE,step(100,100+age,100+age,true));
        }
        assertEquals(java.util.List.of(Cue.RISE,Cue.HUSH,Cue.RECOVER,Cue.COMPLETE),cues);
        assertEquals(12,pulses);
        assertFalse(pulse(39));assertFalse(pulse(100));
    }
    @Test void invalidContextOrSkippedTickCancels(){
        assertEquals(Cue.CANCEL,step(100,259,260,false));
        assertEquals(Cue.CANCEL,step(100,258,260,true));
        assertEquals(Cue.CANCEL,step(100,101,100,true));
        assertEquals(Cue.CANCEL,step(-1,0,1,true));
    }
    @Test void retryBoundaries(){
        assertTrue(canStart(0,-1));assertFalse(canStart(1299,100));assertTrue(canStart(1300,100));
        assertFalse(canStart(100,-2));assertFalse(canStart(99,100));assertFalse(canStart(Long.MAX_VALUE,-1));
    }
}
