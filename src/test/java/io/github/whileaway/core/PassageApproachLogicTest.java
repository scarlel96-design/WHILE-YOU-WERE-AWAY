package io.github.whileaway.core;

import static org.junit.jupiter.api.Assertions.*;
import static io.github.whileaway.core.PassageApproachLogic.*;
import org.junit.jupiter.api.Test;

class PassageApproachLogicTest {
    @Test void entryInteriorReturnAndCooldown() {
        var a = step(initial(), Zone.ENTRY, 100);
        assertEquals(Phase.ENTERED, a.state().phase());
        assertEquals(Cue.NONE, a.cue());
        assertEquals(Cue.NONE, step(a.state(), Zone.SIGN, 119).cue());
        var b = step(a.state(), Zone.SIGN, 120);
        assertEquals(Cue.STEPS, b.cue());
        assertEquals(Phase.UNSETTLED, b.state().phase());
        assertEquals(Cue.NONE, step(b.state(), Zone.SIGN, 140).cue());
        assertEquals(Cue.NONE, step(b.state(), Zone.ENTRY, 139).cue());
        var c = step(b.state(), Zone.ENTRY, 140);
        assertEquals(Cue.RETURNED, c.cue());
        assertEquals(Phase.IDLE, c.state().phase());
        assertEquals(Phase.IDLE, step(c.state(), Zone.ENTRY, 6119).state().phase());
        assertEquals(Phase.ENTERED, step(c.state(), Zone.ENTRY, 6120).state().phase());
    }

    @Test void incompleteVisitsAndTimeoutDoNotEmitCues() {
        assertEquals(Phase.IDLE, step(initial(), Zone.SIGN, 100).state().phase());
        var a = step(initial(), Zone.ENTRY, 100).state();
        assertEquals(Cue.NONE, step(a, Zone.INSIDE, 120).cue());
        assertEquals(Phase.IDLE, step(a, Zone.OUTSIDE, 120).state().phase());
        assertEquals(Phase.IDLE, step(a, Zone.SIGN, 1901).state().phase());
        assertEquals(Phase.IDLE, step(a, Zone.SIGN, 99).state().phase());
        var b = step(a, Zone.SIGN, 120).state();
        var c = step(b, Zone.OUTSIDE, 140);
        assertEquals(Cue.NONE, c.cue());
        assertEquals(6120, c.state().cooldownUntil());
        assertEquals(Phase.IDLE, cancel(b).phase());
        assertEquals(6120, cancel(b).cooldownUntil());
    }
}
