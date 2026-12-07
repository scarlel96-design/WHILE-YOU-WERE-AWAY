package io.github.whileaway.core;

import static io.github.whileaway.core.AfterimageLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AfterimageLogicTest {
    @Test void windupAudioCadenceDoesNotChangeAttackClock(){
        assertFalse(mayPlayWindup(WARNING-1,-1));assertTrue(mayPlayWindup(WARNING,-1));
        for(int t=WARNING;t<WARNING+WINDUP_SOUND_GAP;t++)assertFalse(mayPlayWindup(t,WARNING));
        assertTrue(mayPlayWindup(WARNING+WINDUP_SOUND_GAP,WARNING));
        assertFalse(mayPlayWindup(WARNING,WARNING+1));assertFalse(mayPlayWindup(LIFE,WARNING));
        assertFalse(mayPlayWindup(WARNING,-2));
    }
    private State advance(){
        var s=initial();
        for(int t=0;t<WARNING;t++)s=step(s,t,true,true,false,true).state();
        return s;
    }
    @Test void warningAndSingleHit(){
        var s=step(advance(),WARNING,true,true,false,true).state();
        assertEquals(Phase.WINDUP,s.phase());
        for(int t=WARNING+1;t<WARNING+WINDUP;t++)s=step(s,t,true,true,false,true).state();
        var r=step(s,WARNING+WINDUP,true,true,false,true);
        assertEquals(Cue.HIT,r.cue());assertEquals(Cue.NONE,step(r.state(),65,true,true,false,true).cue());
    }
    @Test void gazeCancelsAtStrikeAndFortyTicksEvade(){
        var s=step(advance(),WARNING,true,true,false,true).state();
        for(int t=WARNING+1;t<64;t++)s=step(s,t,true,true,false,true).state();
        var r=step(s,64,true,true,true,true);assertEquals(Phase.STILL,r.state().phase());
        for(int t=65;t<103;t++)r=step(r.state(),t,true,true,true,true);
        assertEquals(Cue.EVADE,step(r.state(),103,true,true,true,true).cue());
    }
    @Test void occlusionAndGapsCannotHit(){
        var s=step(advance(),40,true,true,false,true).state();
        for(int t=41;t<64;t++)s=step(s,t,true,true,false,true).state();
        assertEquals(Phase.STILL,step(s,64,true,false,false,true).state().phase());
        assertEquals(Cue.END,step(s,65,true,true,false,true).cue());
        assertEquals(Cue.END,step(s,64,false,true,false,true).cue());
        assertTrue(watched(.92,true));assertFalse(watched(.919,true));assertFalse(watched(1,false));
        assertFalse(watched(Double.NaN,true));
    }
}
