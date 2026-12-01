package io.github.whileaway.core;
import static io.github.whileaway.core.FoldedFigureLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class FoldedFigureLogicTest {
    @Test void requiresWarningApproachAndWindupBeforeSingleHit(){
        var a=step(initial(),1,true,true,true,false);
        assertEquals(Cue.WARN,a.cue());
        assertEquals(Phase.WARNING,step(a.state(),40,true,true,true,true).state().phase());
        var b=step(a.state(),41,true,true,true,false);
        assertEquals(Phase.APPROACH,b.state().phase());
        var c=step(b.state(),42,true,true,true,true);
        assertEquals(Cue.WINDUP,c.cue());
        assertEquals(Cue.NONE,step(c.state(),61,true,true,true,true).cue());
        var d=step(c.state(),62,true,true,true,true);
        assertEquals(Cue.HIT,d.cue());
        assertEquals(Cue.NONE,step(d.state(),63,true,true,true,true).cue());
    }
    @Test void retreatOcclusionLossOfReachAndExpiryEndThreat(){
        assertEquals(Cue.NONE,step(initial(),1,true,false,true,true).cue());
        var warned=step(initial(),1,true,true,true,true).state();
        assertEquals(Cue.END,step(warned,2,true,false,true,true).cue());
        assertEquals(Cue.END,step(warned,2,true,true,false,true).cue());
        assertEquals(Cue.END,step(warned,2,false,true,true,true).cue());
        assertEquals(Cue.END,step(warned,100,true,true,true,true).cue());
        var approach=step(warned,41,true,true,true,true).state();
        var windup=step(approach,42,true,true,true,true).state();
        assertEquals(Cue.END,step(windup,43,true,true,true,false).cue());
    }
}
