package io.github.whileaway.core;

import static io.github.whileaway.core.DeepEchoLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class DeepEchoLogicTest {
    @Test void repeatsMeasuredIntervalsAndAddsOneStrikeAfterSilence(){
        var r=sample(sample(sample(empty(),100),109),127);
        assertEquals(3,r.count());
        assertFalse(ready(r,166));assertTrue(ready(r,167));
        assertArrayEquals(new int[]{0,9,27,45},new int[]{cueAt(r,0),cueAt(r,1),cueAt(r,2),cueAt(r,3)});
        assertTrue(ready(r,247));assertFalse(ready(r,248));assertTrue(expired(r,248));
    }
    @Test void invalidCadenceResetsAndFourthSampleSlidesWindow(){
        var r=sample(sample(empty(),100),105);
        assertEquals(1,r.count());
        r=sample(r,136);assertEquals(1,r.count());
        r=sample(r,130);assertEquals(1,r.count());
        r=sample(sample(sample(r,136),166),180);
        assertEquals(3,r.count());
        assertEquals(136,r.first());assertEquals(166,r.second());assertEquals(180,r.third());
        assertFalse(ready(r,179));assertTrue(expired(r,179));
    }
    @Test void everyAllowedCadenceAndFragmentFitsTheReservationAndAirVolume(){
        for(int a=MIN_GAP;a<=MAX_GAP;a++)for(int b=MIN_GAP;b<=MAX_GAP;b++){
            var r=sample(sample(sample(empty(),1),1+a),1+a+b);
            assertEquals(a+2*b,cueAt(r,3));
            assertTrue(cueAt(r,3)+VISUAL<LIMIT);
        }
        for(int i=0;i<3;i++)for(int age=0;age<VISUAL;age++){
            assertTrue(height(age,i)>=.12&&height(age,i)+.30<3);
        }
        assertFalse(canStart(99,100));assertFalse(canStart(6099,100));
        assertTrue(canStart(6100,100));assertTrue(canStart(0,-1));
    }
}
