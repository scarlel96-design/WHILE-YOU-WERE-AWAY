package io.github.whileaway.core;

import static io.github.whileaway.core.HallEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class HallEchoLogicTest {
    @Test void warningPrecedesAnomalyAndRecoveryFromEitherEnd() {
        for (Zone end : new Zone[]{Zone.END_A,Zone.END_B}) {
            var entered=step(initial(),end,100).state();
            assertEquals(Phase.ENTERED,entered.phase());
            assertEquals(Cue.NONE,step(entered,Zone.APPROACH,120).cue());
            var warning=step(entered,Zone.ROOM,120);
            assertEquals(Cue.WARNING,warning.cue());
            assertEquals(Cue.NONE,step(warning.state(),Zone.APPROACH,159).cue());
            var start=step(warning.state(),Zone.APPROACH,160);
            assertEquals(Cue.START,start.cue());
            assertEquals(Cue.NONE,step(start.state(),Zone.ROOM,259).cue());
            assertEquals(Cue.STOP,step(start.state(),end,170).cue());
            var stop=step(start.state(),Zone.ROOM,260);
            assertEquals(Cue.STOP,stop.cue());
            assertEquals(Phase.RECOVERY,stop.state().phase());
            assertEquals(Cue.NONE,step(stop.state(),Zone.APPROACH,270).cue());
            var idle=step(stop.state(),end,280).state();
            assertEquals(Phase.IDLE,step(idle,end,6119).state().phase());
            assertEquals(Phase.ENTERED,step(idle,end,6120).state().phase());
        }
    }

    @Test void cancelTimeoutAndWrongOrderDoNotActivate() {
        assertEquals(Cue.NONE,step(initial(),Zone.APPROACH,100).cue());
        var entered=step(initial(),Zone.END_A,100).state();
        assertEquals(Phase.IDLE,step(entered,Zone.ROOM,1301).state().phase());
        var warned=step(entered,Zone.ROOM,120).state();
        assertEquals(Phase.IDLE,step(warned,Zone.END_B,130).state().phase());
        assertEquals(6120,step(warned,Zone.OUTSIDE,140).state().cooldownUntil());
        var active=step(warned,Zone.APPROACH,160).state();
        assertEquals(Cue.STOP,cancel(active).cue());
        assertEquals(Cue.STOP,step(active,Zone.OUTSIDE,170).cue());
        assertEquals(Cue.STOP,step(active,Zone.ROOM,159).cue());
        assertEquals(Cue.NONE,cancel(cancel(active).state()).cue());
    }

    @Test void overheadModelNeverEntersPlayerHeadroom() {
        assertEquals(6.0,tileHeight(0),1e-9);
        assertEquals(4.45,tileHeight(50),1e-9);
        assertEquals(6.0,tileHeight(100),1e-9);
        for (int i=-20;i<=120;i++) {
            double h=tileHeight(i);
            assertTrue(h>=4.45-1e-9 && h<=6.0+1e-9);
            assertEquals(h,tileHeight(100-i),1e-9);
        }
    }
}
