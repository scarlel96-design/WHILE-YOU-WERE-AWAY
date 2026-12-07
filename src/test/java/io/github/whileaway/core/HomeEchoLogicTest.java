package io.github.whileaway.core;

import static io.github.whileaway.core.HomeEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class HomeEchoLogicTest {
    @Test void freshReturnRequired(){
        var r=empty();
        for(int n=0;n<30;n++)r=sample(r,0,true);
        assertFalse(ready(r,500,0));
        r=sample(r,1023,false);assertFalse(r.departed());
        r=sample(r,1024,false);assertTrue(r.departed());
        for(int n=0;n<DWELL-1;n++)r=sample(r,0,true);
        assertFalse(ready(r,500,0));
        r=sample(r,0,false);assertEquals(0,r.dwell());
        for(int n=0;n<DWELL;n++)r=sample(r,0,true);
        assertFalse(ready(r,399,0));assertTrue(ready(r,400,0));
        assertFalse(ready(r,ARM_LIMIT+1,0));
        assertEquals(empty(),sample(r,Double.NaN,true));
    }
    @Test void boundedRecordWindow(){
        assertTrue(recordWindow(1200,0,36));
        assertFalse(recordWindow(1201,0,36));
        assertFalse(recordWindow(1200,0,37));
        assertFalse(recordWindow(0,1,0));
        assertFalse(recordWindow(1,0,Double.POSITIVE_INFINITY));
    }
    @Test void exactSequenceAndCancel(){
        for(int n=1;n<=TOTAL;n++)assertEquals(n==APPEAR?Cue.SHOW:n==HIDE?Cue.HIDE:n==TOTAL?Cue.COMPLETE:Cue.NONE,
                step(100,99+n,100+n,true));
        assertEquals(Cue.NONE,step(100,100,100,true));
        assertEquals(Cue.CANCEL,step(100,100,102,true));
        assertEquals(Cue.CANCEL,step(100,100,101,false));
    }
}
