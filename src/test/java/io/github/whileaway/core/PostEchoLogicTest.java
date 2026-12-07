package io.github.whileaway.core;
import static io.github.whileaway.core.PostEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class PostEchoLogicTest {
    @Test void timelineAndReservation(){
        var cues=new java.util.ArrayList<Cue>();
        for(long age=1;age<=TOTAL;age++){
            var cue=step(100,99+age,100+age,true);
            if(cue!=Cue.NONE)cues.add(cue);
            assertEquals(Cue.NONE,step(100,100+age,100+age,true));
        }
        assertEquals(java.util.List.of(Cue.LEFT,Cue.RIGHT,Cue.CENTER,Cue.COMPLETE),cues);
        var w=EncounterTempo.claim(null,EncounterTempo.Kind.POST,100);
        assertTrue(EncounterTempo.active(w,EncounterTempo.Kind.POST,100+TOTAL));
        assertTrue(EncounterTempo.blocked(w,100+TOTAL+1));
    }
    @Test void invalidAndRetry(){
        assertEquals(Cue.CANCEL,step(100,129,130,false));
        assertEquals(Cue.CANCEL,step(100,128,130,true));
        assertEquals(Cue.CANCEL,step(100,101,100,true));
        assertEquals(Cue.CANCEL,step(100,240,241,true));
        assertTrue(canStart(0,-1));assertFalse(canStart(1299,100));
        assertTrue(canStart(1300,100));assertFalse(canStart(Long.MAX_VALUE,-1));
    }
}
