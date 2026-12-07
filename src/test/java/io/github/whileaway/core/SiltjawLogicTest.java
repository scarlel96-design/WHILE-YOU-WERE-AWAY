package io.github.whileaway.core;
import static io.github.whileaway.core.SiltjawLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SiltjawLogicTest {
    @Test void boundedArm(){
        assertFalse(armed(219,0));assertTrue(armed(220,0));assertTrue(armed(1200,0));
        assertFalse(armed(1201,0));assertTrue(expired(1201,0));assertTrue(expired(0,1));
    }
    @Test void warningWindupSingleBite(){
        State s=initial();int hits=0,warnings=0;
        for(int n=0;n<LIFE;n++){
            var r=step(s,n,true,true,true,true);s=r.state();
            if(r.cue()==Cue.HIT){hits++;assertEquals(WARNING+WINDUP,n);}
            if(r.cue()==Cue.WARN_BITE){warnings++;assertEquals(WARNING,n);}
        }
        assertEquals(1,hits);assertEquals(1,warnings);assertEquals(Phase.END,s.phase());
    }
    @Test void surfaceAndLostSightEscape(){
        assertEquals(Cue.ESCAPE,step(initial(),0,true,false,true,true).cue());
        State s=initial();
        for(int n=0;n<LOST;n++){
            var r=step(s,n,true,true,false,true);s=r.state();
            assertEquals(n==LOST-1?Cue.ESCAPE:Cue.NONE,r.cue());
        }
    }
    @Test void rangeLossRestartsWindup(){
        State s=initial();
        for(int n=0;n<=WARNING+WINDUP*2;n++){
            var r=step(s,n,true,true,true,n!=WARNING+WINDUP-1);s=r.state();
            if(n<WARNING+WINDUP*2)assertNotEquals(Cue.HIT,r.cue());
            else assertEquals(Cue.HIT,r.cue());
        }
    }
    @Test void invalidClockAndContext(){
        assertEquals(Cue.EXPIRE,step(initial(),2,true,true,true,true).cue());
        assertEquals(Cue.EXPIRE,step(initial(),0,false,true,true,true).cue());
        assertEquals(Cue.EXPIRE,step(initial(),-1,true,true,true,true).cue());
    }
    @Test void movementBounded(){
        for(int a=-30;a<=30;a++)for(int b=-30;b<=30;b++){
            double x=a/10.0,y=b/10.0,z=advance(x,y);
            assertTrue(Math.abs(z-x)<=SPEED+1e-9);
            assertTrue(z>=-3&&z<=3);assertTrue(Math.abs(z-y)<=Math.abs(x-y)+1e-9);
        }
        assertThrows(IllegalArgumentException.class,()->advance(0,Double.NaN));
        assertThrows(IllegalArgumentException.class,()->advance(4,0));
    }
}
