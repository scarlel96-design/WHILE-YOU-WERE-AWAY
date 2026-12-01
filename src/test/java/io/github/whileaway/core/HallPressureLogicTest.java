package io.github.whileaway.core;

import static io.github.whileaway.core.HallPressureLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class HallPressureLogicTest {
    @Test void warningAndFourContinuousSamplesPermitOnlyOneStrike() {
        var warning=step(initial(),true,true,100);
        assertEquals(Cue.WARNING,warning.cue());
        var state=warning.state();
        for(long now=110;now<140;now+=10) {
            var next=step(state,true,true,now);
            assertEquals(Cue.NONE,next.cue());
            state=next.state();
        }
        var strike=step(state,true,true,140);
        assertEquals(Cue.STRIKE,strike.cue());
        assertEquals(Phase.RESOLVED,strike.state().phase());
        for(long now=150;now<=240;now+=10)
            assertEquals(Cue.NONE,step(strike.state(),true,true,now).cue());
    }

    @Test void retreatAndReentryCannotRearmSamePulse() {
        var warning=step(initial(),true,true,100).state();
        var evaded=step(warning,true,false,110);
        assertEquals(Cue.EVADED,evaded.cue());
        assertEquals(Phase.RESOLVED,evaded.state().phase());
        assertEquals(Cue.NONE,step(evaded.state(),true,true,150).cue());
    }

    @Test void missedSamplesOrIneligibilityNeverStrike() {
        var warning=step(initial(),true,true,100).state();
        for(long now:new long[]{99,100,111,140,1000}) {
            var result=step(warning,true,true,now);
            assertEquals(Cue.NONE,result.cue());
            assertEquals(Phase.RESOLVED,result.state().phase());
        }
        assertEquals(Phase.RESOLVED,step(warning,false,true,110).state().phase());
        assertEquals(Phase.RESOLVED,step(initial(),false,true,100).state().phase());
    }

    @Test void zoneAndHealthBoundariesExcludeSafeRoutes() {
        int count=0;
        for(int a=-7;a<=7;a++) for(int l=-9;l<=9;l++) for(int y=0;y<=6;y++) {
            boolean expected=a>=-3&&a<=3&&l>=-2&&l<=2&&y>=1&&y<=3;
            assertEquals(expected,inside(a,l,y));
            if(inside(a,l,y))count++;
        }
        assertEquals(105,count);
        assertTrue(healthEligible(8));
        assertFalse(healthEligible(7.99f));
        assertFalse(healthEligible(Float.NaN));
        assertFalse(healthEligible(Float.POSITIVE_INFINITY));
    }
}
