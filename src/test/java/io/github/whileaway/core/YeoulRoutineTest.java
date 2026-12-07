package io.github.whileaway.core;

import static io.github.whileaway.core.YeoulRoutine.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class YeoulRoutineTest {
    @Test void exactDailyBoundariesAndNegativeTime(){
        long[] starts={0,2000,5000,7500,10000,11500,13000,15000,24000};
        Task[] expected={Task.HOME,Task.MORNING_WALK,Task.APPROACH,Task.LIGHT,Task.WORKSHOP,Task.REST,Task.EVENING_WALK,Task.HOME};
        for(int i=0;i<expected.length;i++){
            assertEquals(expected[i],at(starts[i]));
            assertEquals(expected[i],at(starts[i+1]-1));
            assertEquals(expected[i],at(starts[i]-24000));
            assertEquals(expected[i],at(starts[i]+24000));
        }
    }
    @Test void boundedPairwiseTravel(){
        for(var a:Task.values())for(var b:Task.values()){
            int x=a.dx-b.dx,z=a.dz-b.dz;
            assertTrue(x*x+z*z<=48*48);
        }
    }
}
