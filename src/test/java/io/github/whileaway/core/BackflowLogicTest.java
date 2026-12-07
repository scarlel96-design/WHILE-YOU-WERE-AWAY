package io.github.whileaway.core;

import static io.github.whileaway.core.BackflowLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class BackflowLogicTest {
    @Test void stationaryGateAndExactSequence(){
        var s=begin(100);
        for(int n=1;n<20;n++){var r=step(s,100+n,true,true);assertEquals(Cue.NONE,r.cue());s=r.state();}
        s=step(s,120,true,false).state();assertEquals(0,s.streak());
        for(int n=121;n<140;n++)s=step(s,n,true,true).state();
        var r=step(s,140,true,true);assertEquals(Cue.BEGIN,r.cue());s=r.state();
        assertEquals(Cue.NONE,step(s,140,true,false).cue());
        for(long n=141;n<=228;n++){
            r=step(s,n,true,false);s=r.state();
            assertEquals(n==164?Cue.REVERSE:n==204?Cue.SETTLE:n==228?Cue.COMPLETE:Cue.NONE,r.cue());
        }
    }
    @Test void boundedFailureAndRetry(){
        var s=begin(0);
        assertEquals(Cue.CANCEL,step(s,2,true,true).cue());
        assertEquals(Cue.CANCEL,step(s,1,false,true).cue());
        for(int n=1;n<=80;n++)s=step(s,n,true,false).state();
        assertEquals(Cue.CANCEL,step(s,81,true,true).cue());
        assertFalse(canStart(1199,0));assertTrue(canStart(1200,0));
        assertFalse(canStart(Long.MAX_VALUE,-1));
        assertEquals(Cue.CANCEL,step(new State(0,30,20,20),31,false,true).cue());
    }
    @Test void packetsStayInFiniteArc(){
        for(int stream=0;stream<3;stream++){
            assertEquals(0,point(stream*12L,stream).progress(),1e-9);
            assertEquals(1,point(stream*12L+32,stream).progress(),1e-9);
            for(int n=0;n<64;n++){
                var p=point(n,stream);
                if(p!=null){assertTrue(p.progress()>=0&&p.progress()<=1);assertTrue(p.height()>=.18&&p.height()<=1.38);}
            }
        }
        assertNull(point(-1,0));assertNull(point(64,0));assertNull(point(0,3));
    }
}
