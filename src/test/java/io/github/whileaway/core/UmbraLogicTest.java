package io.github.whileaway.core;

import static io.github.whileaway.core.UmbraLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class UmbraLogicTest {
    private State approach(){
        var s=initial();
        for(int t=0;t<=WARNING;t++){
            var r=step(s,t,true,4,true,true);
            assertEquals(t==WARNING?Cue.APPROACH:Cue.NONE,r.cue());s=r.state();
        }
        return s;
    }
    private State preHit(){
        var s=step(approach(),WARNING+1,true,4,true,true).state();
        assertEquals(Phase.WINDUP,s.phase());
        for(int t=WARNING+2;t<WARNING+1+WINDUP;t++){
            var r=step(s,t,true,9,true,true);
            assertEquals(Cue.NONE,r.cue());s=r.state();
        }
        return s;
    }
    @Test void exactWarningAndWindupPermitOnlyOneStrike(){
        int t=WARNING+1+WINDUP;
        var r=step(preHit(),t,true,9,true,true);
        assertEquals(Cue.HIT,r.cue());
        assertEquals(Phase.END,r.state().phase());
        assertEquals(Cue.NONE,step(r.state(),t+1,true,0,true,true).cue());
    }
    @Test void brightnessAtStrikeBoundaryCancelsAndSustainedLightEnds(){
        int t=WARNING+1+WINDUP;
        var r=step(preHit(),t,true,BRIGHT,true,true);
        assertEquals(Cue.NONE,r.cue());assertEquals(Phase.APPROACH,r.state().phase());
        for(int i=1;i<RETREAT;i++){
            r=step(r.state(),t+i,true,BRIGHT,true,true);
            assertEquals(i==RETREAT-1?Cue.ESCAPE:Cue.NONE,r.cue());
        }
        assertEquals(Phase.END,r.state().phase());
    }
    @Test void lightBeforeWarningAndInterruptedLightAreHandled(){
        var s=initial();
        for(int t=0;t<RETREAT-1;t++)s=step(s,t,true,15,true,true).state();
        assertEquals(0,step(s,RETREAT-1,true,9,true,true).state().bright());
        assertEquals(Cue.ESCAPE,step(s,RETREAT-1,true,15,true,true).cue());
    }
    @Test void lossOfSightReachAndInvalidTimeCancelWithoutDamage(){
        int t=WARNING+1+WINDUP;
        assertEquals(Cue.NONE,step(preHit(),t,true,0,false,true).cue());
        assertEquals(Cue.NONE,step(preHit(),t,true,0,true,false).cue());
        assertEquals(Cue.END,step(preHit(),t,false,0,true,true).cue());
        assertEquals(Cue.END,step(preHit(),t+1,true,0,true,true).cue());
        assertEquals(Cue.END,step(initial(),2,true,0,true,true).cue());
        assertEquals(Cue.END,step(initial(),0,true,-1,true,true).cue());
        var s=initial();
        for(int age=0;age<LIFE;age++)s=step(s,age,true,0,false,false).state();
        assertEquals(Cue.END,step(s,LIFE,true,0,true,true).cue());
    }
}
