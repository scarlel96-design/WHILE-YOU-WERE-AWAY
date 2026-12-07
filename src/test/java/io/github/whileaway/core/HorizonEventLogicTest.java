package io.github.whileaway.core;

import static io.github.whileaway.core.HorizonEventLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class HorizonEventLogicTest {
    @Test void exactTimelineAndCompletion(){
        var s=start(100);
        for(int age=1;age<TOTAL;age++){
            s=step(s,100+age,true);
            assertEquals(age<WARNING?Phase.WARNING:age<WARNING+ACTIVE?Phase.ACTIVE:Phase.RECOVERY,s.phase());
            assertFalse(completed(s,100+age,true));
        }
        assertTrue(completed(s,100+TOTAL,true));
        assertEquals(Phase.END,step(s,100+TOTAL,true).phase());
    }
    @Test void discontinuityAndCancellationCannotComplete(){
        var s=start(100);
        assertEquals(Phase.END,step(s,99,true).phase());
        assertEquals(Phase.END,step(s,102,true).phase());
        assertEquals(Phase.END,step(s,101,false).phase());
        for(int age=1;age<TOTAL;age++)s=step(s,100+age,true);
        assertFalse(completed(s,100+TOTAL,false));
        assertFalse(completed(s,101+TOTAL,true));
        assertEquals(Phase.END,step(s,100+TOTAL,false).phase());
    }
    @Test void cooldownAndMotionStayWithinEnvelope(){
        assertTrue(canStart(0,-1));
        assertFalse(canStart(100,101));
        assertFalse(canStart(100+COOLDOWN-1,100));
        assertTrue(canStart(100+COOLDOWN,100));
        for(int segment=0;segment<8;segment++){
            assertEquals(0,lift(0,segment),1e-8);
            assertEquals(0,lift(ACTIVE,segment),1e-8);
            for(int age=0;age<=ACTIVE;age++){
                double n=lift(age,segment);
                assertTrue(n>=-1e-8&&n<=14+1e-8);
                assertTrue(22+n+8.05<49);
            }
        }
    }
}
