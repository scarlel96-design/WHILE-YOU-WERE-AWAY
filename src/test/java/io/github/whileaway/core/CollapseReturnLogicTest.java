package io.github.whileaway.core;

import static io.github.whileaway.core.CollapseReturnLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CollapseReturnLogicTest {
    @Test void distanceAndRetryBoundaries(){
        assertFalse(departed(48*48-1));assertTrue(departed(48*48));
        assertFalse(departed(Double.POSITIVE_INFINITY));assertFalse(departed(Double.NaN));
        assertTrue(near(144));assertFalse(near(145));assertFalse(near(-1));
        assertFalse(canStart(699,100));assertTrue(canStart(700,100));
        assertFalse(canStart(99,100));assertFalse(canStart(Long.MAX_VALUE,-1));
    }
    @Test void completeOnlyOnContinuousValidSequence(){
        var cues=new java.util.ArrayList<Cue>();
        for(long t=101;t<=100+TOTAL;t++){
            var c=step(100,t-1,t,true);
            if(c!=Cue.NONE)cues.add(c);
            assertEquals(Cue.NONE,step(100,t,t,true));
        }
        assertEquals(java.util.List.of(Cue.APPEAR,Cue.RECOVER,Cue.COMPLETE),cues);
        assertEquals(Cue.CANCEL,step(100,199,200,false));
        assertEquals(Cue.CANCEL,step(100,198,200,true));
        assertEquals(Cue.CANCEL,step(100,100,99,true));
    }
    @Test void onlyThreeFragmentsAndAllInsideSweptVolume(){
        for(int age=0;age<VISIBLE;age++){
            int count=0;
            for(int i=0;i<7;i++)if(fragmentVisible(age,i)){
                count++;
                double y=CollapseLogic.MIN_Y+fragmentRise(age,i);
                assertTrue(y>=CollapseLogic.MIN_Y&&y+3.1<CollapseLogic.MAX_Y);
            }
            assertEquals(3,count);
        }
        assertFalse(fragmentVisible(-1,1));assertFalse(fragmentVisible(VISIBLE,3));
        assertThrows(IllegalArgumentException.class,()->fragmentRise(0,2));
    }
}
