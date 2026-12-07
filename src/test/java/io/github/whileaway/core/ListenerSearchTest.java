package io.github.whileaway.core;

import static io.github.whileaway.core.ListenerSearch.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ListenerSearchTest {
    @Test void hiddenMovementCannotRefreshPointOrTime(){
        var m=observe(null,50,true,false,4,70,-5);
        assertEquals(new Point(4,70,-5),goal(m,50,true,false));
        for(int age=51;age<80;age++){
            m=observe(m,age,false,false,100+age,90,1000);
            assertEquals(50,m.seenAt());
            assertEquals(new Point(4,70,-5),goal(m,age,true,false));
        }
        assertNull(observe(m,80,false,false,8,70,-6));
        assertNull(goal(m,80,true,false));
    }
    @Test void quietAndNonTrackingDoNotAuthorizeInvestigation(){
        var m=observe(null,50,true,false,4,70,-5);
        assertNull(observe(m,51,true,true,4,70,-5));
        assertNull(goal(m,51,true,true));
        assertNull(goal(m,51,false,false));
        assertNull(observe(m,49,false,false,4,70,-5));
        assertNull(observe(m,ListenerLogic.LIFE,true,false,4,70,-5));
        assertNull(observe(null,50,false,false,4,70,-5));
        assertEquals(new Point(7,70,8),goal(observe(m,52,true,false,7,70,8),52,true,false));
    }
    @Test void boundedPathRequestCadence(){
        assertTrue(mayRepath(40,-1));assertFalse(mayRepath(44,40));
        assertTrue(mayRepath(45,40));assertFalse(mayRepath(39,40));
        assertFalse(mayRepath(ListenerLogic.LIFE,40));assertFalse(mayRepath(40,-2));
    }
    @Test void rememberedPointNeverSubstitutesForLiveAttackSight(){
        var state=ListenerLogic.initial();
        for(int t=0;t<=ListenerLogic.WARNING;t++)
            state=ListenerLogic.step(state,t,true,false,true,true).state();
        state=ListenerLogic.step(state,41,true,false,true,true).state();
        for(int t=42;t<61;t++)state=ListenerLogic.step(state,t,true,false,true,true).state();
        var m=observe(null,60,true,false,4,70,-5);
        assertNotNull(goal(observe(m,61,false,false,99,99,99),61,true,false));
        var hit=ListenerLogic.step(state,61,true,false,false,true);
        assertEquals(ListenerLogic.Cue.NONE,hit.cue());
        assertEquals(ListenerLogic.Phase.TRACK,hit.state().phase());
    }
}
