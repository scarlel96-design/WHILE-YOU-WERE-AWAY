package io.github.whileaway.core;

import static io.github.whileaway.core.CollapseLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CollapseLogicTest {
    @Test void exactPhasesAndDiscontinuity(){
        var found=new java.util.ArrayList<Cue>();
        for(long t=101;t<=100+TOTAL;t++){
            var c=step(100,t-1,t,true);
            if(c!=Cue.NONE)found.add(c);
            assertEquals(Cue.NONE,step(100,t,t,true));
        }
        assertEquals(java.util.List.of(Cue.APPEAR,Cue.FRACTURE,Cue.RECOVER,Cue.COMPLETE),found);
        assertEquals(Cue.CANCEL,step(100,138,140,true));
        assertEquals(Cue.CANCEL,step(100,139,140,false));
        assertFalse(canStart(6099,100));assertTrue(canStart(6100,100));
        assertFalse(canStart(Long.MAX_VALUE,-1));
    }
    @Test void eachSectionFallsWithinCertifiedVolume(){
        assertEquals(49,SECTIONS*7);
        for(int s=0;s<SECTIONS;s++){
            assertEquals(0,drop(fallStart(s),s));
            double prior=0;
            for(int age=0;age<=ACTIVE;age++){
                double d=drop(age,s);assertTrue(d>=prior&&d<=MAX_DROP);
                assertTrue(BASE-d>=MIN_Y&&BASE-d+10.3<MAX_Y);
                if(age>=fallStart(s)+65)assertFalse(visible(age,s));
                prior=d;
            }
        }
        assertTrue(fallStart(3)<fallStart(0));
    }
    @Test void loadedBeforeHeightAndAllRotationsBounded(){
        var o=new HorizonColumns.Column(-16,70,-32);
        for(int t=0;t<4;t++){
            var seen=new java.util.HashSet<HorizonColumns.Column>();
            assertTrue(clear(o,t,p->{seen.add(p);return true;},p->p.y()-3));
            assertEquals(663,seen.size());
            int[] queries={0};
            assertFalse(clear(o,t,p->false,p->{queries[0]++;return 0;}));
            assertEquals(0,queries[0]);
            assertFalse(clear(o,t,p->true,p->p.y()-2));
        }
    }
}
