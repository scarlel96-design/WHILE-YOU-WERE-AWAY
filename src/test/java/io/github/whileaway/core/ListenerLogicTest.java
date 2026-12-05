package io.github.whileaway.core;

import static io.github.whileaway.core.ListenerLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ListenerLogicTest {
    private State track(){
        var s=initial();
        for(int t=0;t<=WARNING;t++)s=step(s,t,true,false,true,true).state();
        assertEquals(Phase.TRACK,s.phase());
        return s;
    }
    @Test void warningPrecedesWindupAndSingleStrike(){
        var s=track();
        var r=step(s,41,true,false,true,true);
        assertEquals(Cue.WINDUP,r.cue());
        s=r.state();
        for(int t=42;t<61;t++){
            r=step(s,t,true,false,true,true);
            assertEquals(Cue.NONE,r.cue());s=r.state();
        }
        r=step(s,61,true,false,true,true);
        assertEquals(Cue.HIT,r.cue());
        assertEquals(Cue.NONE,step(r.state(),62,true,false,true,true).cue());
    }
    @Test void quietCancelsWindupBeforeDamageAndAllowsEscape(){
        var s=step(track(),41,true,false,true,true).state();
        for(int t=42;t<61;t++)s=step(s,t,true,false,true,true).state();
        var r=step(s,61,true,true,true,true);
        assertEquals(Phase.TRACK,r.state().phase());
        assertEquals(Cue.NONE,r.cue());
        s=r.state();
        for(int t=62;t<90;t++)s=step(s,t,true,true,true,true).state();
        assertEquals(Cue.EVADE,step(s,90,true,true,true,true).cue());
    }
    @Test void lossOfSightOrReachCancelsStrike(){
        for(boolean sight:new boolean[]{false,true}){
            var s=step(track(),41,true,false,true,true).state();
            for(int t=42;t<61;t++)s=step(s,t,true,false,true,true).state();
            var r=step(s,61,true,false,sight,!sight);
            assertEquals(Phase.TRACK,r.state().phase());
            assertEquals(Cue.NONE,r.cue());
        }
    }
    @Test void expirationDiscontinuityAndEligibilityEndEncounter(){
        assertEquals(Cue.END,step(initial(),40,true,false,true,true).cue());
        var s=step(initial(),0,true,false,true,true).state();
        assertEquals(Cue.END,step(s,2,true,false,true,true).cue());
        assertEquals(Cue.END,step(s,1,false,false,true,true).cue());
        for(int t=1;t<LIFE;t++)s=step(s,t,true,false,false,false).state();
        assertEquals(Cue.END,step(s,LIFE,true,false,false,false).cue());
    }
}
