package io.github.whileaway.core;

import static io.github.whileaway.core.UmbraRoutePolicy.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class UmbraRoutePolicyTest {
    @Test void fixedFailureCycleAndCardinalOffsets(){
        assertEquals(Route.LEFT,afterFailure(Route.DIRECT));
        assertEquals(Route.RIGHT,afterFailure(Route.LEFT));
        assertEquals(Route.DIRECT,afterFailure(Route.RIGHT));
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++){
            var left=offset(Route.LEFT,dx,dz);var right=offset(Route.RIGHT,dx,dz);
            assertEquals(new Offset(0,0),offset(Route.DIRECT,dx,dz));
            assertEquals(9,left.x()*left.x()+left.z()*left.z());
            assertEquals(-left.x(),right.x());assertEquals(-left.z(),right.z());
        }
        assertEquals(new Offset(0,3),offset(Route.LEFT,4,0));
        assertEquals(new Offset(-3,0),offset(Route.LEFT,0,4));
    }
    @Test void brightOrHiddenOrWarningNeverPursues(){
        for(int light=0;light<=15;light++){
            assertEquals(light<UmbraLogic.BRIGHT,canPursue(true,true,light));
            assertFalse(canPursue(false,true,light));
            assertFalse(canPursue(true,false,light));
        }
        assertFalse(canPursue(true,true,-1));
    }
    @Test void cadenceAndFlankLifetimeAreBounded(){
        assertTrue(mayRepath(50,-1));assertFalse(mayRepath(54,50));
        assertTrue(mayRepath(55,50));assertFalse(mayRepath(49,50));
        assertFalse(mayRepath(UmbraLogic.LIFE,0));assertFalse(mayRepath(50,-2));
        assertTrue(keepFlank(79,50,4));assertFalse(keepFlank(80,50,4));
        assertFalse(keepFlank(51,50,5));assertFalse(keepFlank(49,50,0));
        assertFalse(keepFlank(51,50,Double.NaN));assertFalse(keepFlank(51,-1,0));
    }
    @Test void detourDoesNotReplaceLiveStrikeGuards(){
        var s=UmbraLogic.initial();
        for(int t=0;t<=UmbraLogic.WARNING;t++)s=UmbraLogic.step(s,t,true,4,true,true).state();
        s=UmbraLogic.step(s,51,true,4,true,true).state();
        for(int t=52;t<75;t++)s=UmbraLogic.step(s,t,true,4,true,true).state();
        assertEquals(UmbraLogic.Cue.NONE,UmbraLogic.step(s,75,true,10,true,true).cue());
        assertEquals(UmbraLogic.Cue.NONE,UmbraLogic.step(s,75,true,4,false,true).cue());
        assertEquals(UmbraLogic.Cue.NONE,UmbraLogic.step(s,75,true,4,true,false).cue());
        assertEquals(UmbraLogic.Cue.HIT,UmbraLogic.step(s,75,true,4,true,true).cue());
    }
}
