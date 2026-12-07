package io.github.whileaway.core;

import static io.github.whileaway.core.EmptyTrainLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class EmptyTrainLogicTest {
    @Test void everyCarAndWheelRemainInsideGuard(){
        for(int age=0;age<VISIBLE;age++)for(int car=0;car<CARS;car++){
            assertTrue(x(age,car)>=-CollapseLogic.HALF_WIDTH);
            assertTrue(x(age,car)+CAR_LENGTH<=CollapseLogic.HALF_WIDTH);
            assertTrue(BASE_Y-.65>=CollapseLogic.MIN_Y&&BASE_Y+5.05<=CollapseLogic.MAX_Y);
            assertTrue(FRONT_Z-2>=CollapseLogic.DISTANCE-CollapseLogic.HALF_DEPTH
                    &&FRONT_Z+2<=CollapseLogic.DISTANCE+CollapseLogic.HALF_DEPTH);
            if(car>0)assertEquals(CAR_LENGTH+GAP,x(age,car)-x(age,car-1),.00001);
        }
        assertFalse(visible(104,0));assertTrue(visible(104,1));assertTrue(visible(119,2));
        assertFalse(visible(120,2));assertFalse(visible(0,3));
    }
    @Test void exactTimelineAndCancellation(){
        var cues=new java.util.ArrayList<Cue>();
        for(long t=101;t<=100+TOTAL;t++){
            var c=step(100,t-1,t,true);if(c!=Cue.NONE)cues.add(c);
            assertEquals(Cue.NONE,step(100,t,t,true));
        }
        assertEquals(java.util.List.of(Cue.APPEAR,Cue.SILENCE,Cue.COMPLETE),cues);
        assertEquals(Cue.CANCEL,step(100,298,300,true));
        assertEquals(Cue.CANCEL,step(100,299,300,false));
    }
    @Test void duskAndRetryBoundaries(){
        assertFalse(dusk(10999));assertTrue(dusk(11000));assertTrue(dusk(12999));assertFalse(dusk(13000));
        assertTrue(dusk(11000-24000));assertFalse(canStart(1299,100));assertTrue(canStart(1300,100));
        assertFalse(canStart(99,100));assertFalse(canStart(Long.MAX_VALUE,-1));assertFalse(canStart(100,-2));
    }
}
