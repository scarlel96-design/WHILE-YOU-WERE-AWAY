package io.github.whileaway.core;
import static io.github.whileaway.core.UnclaimedLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class UnclaimedLogicTest {
    @Test void turnAwayThenStableGaze(){
        var s=begin(100);
        for(long n=101;n<=129;n++){var r=step(s,n,true,true,-1);assertEquals(Cue.NONE,r.cue());s=r.state();}
        var shown=step(s,130,true,true,-1);assertEquals(Cue.SHOW,shown.cue());s=shown.state();
        assertEquals(Cue.NONE,step(s,130,true,true,1).cue());
        for(long n=131;n<=135;n++){var r=step(s,n,true,true,1);assertEquals(Cue.NONE,r.cue());s=r.state();}
        var hide=step(s,136,true,true,1);assertEquals(Cue.HIDE,hide.cue());s=hide.state();
        for(long n=137;n<=155;n++){var r=step(s,n,true,true,1);assertEquals(Cue.NONE,r.cue());s=r.state();}
        assertEquals(Cue.COMPLETE,step(s,156,true,true,1).cue());
    }
    @Test void noWitnessOnCancellationOrMissedTick(){
        var s=begin(0);
        assertEquals(Cue.CANCEL,step(s,2,true,true,1).cue());
        assertEquals(Cue.CANCEL,step(s,1,false,true,1).cue());
        assertEquals(Cue.CANCEL,step(s,1,true,true,Double.NaN).cue());
        for(int n=1;n<=110;n++)s=step(s,n,true,true,1).state();
        assertEquals(Cue.CANCEL,step(s,111,true,true,1).cue());
        var shown=new State(0,30,30,-1,0);
        assertEquals(Cue.CANCEL,step(shown,31,true,false,1).cue());
        assertEquals(Cue.CANCEL,step(new State(0,99,30,-1,0),100,true,true,1).cue());
        assertTrue(canStart(1200,0));assertFalse(canStart(1199,0));
        assertFalse(canStart(Long.MAX_VALUE,-1));
    }
    @Test void lookingAwayResetsStreak(){
        var s=new State(0,30,30,-1,0);
        for(int n=31;n<=35;n++)s=step(s,n,true,true,1).state();
        s=step(s,36,true,true,0).state();assertEquals(0,s.streak());
        assertEquals(Cue.NONE,step(s,37,true,true,1).cue());
    }
}
