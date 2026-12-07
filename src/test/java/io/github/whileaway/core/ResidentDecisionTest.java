package io.github.whileaway.core;

import static io.github.whileaway.core.ResidentDecision.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ResidentDecisionTest {
    @Test void priorityAndDistanceBoundary(){
        for(var task:Cell.values())for(var home:Cell.values()){
            var expected=task==Cell.CLEAR?Action.TASK:home==Cell.CLEAR?Action.HOME:Action.PAUSE;
            assertEquals(expected,choose(task,home,2304,2304));
        }
        assertEquals(Action.HOME,choose(Cell.CLEAR,Cell.CLEAR,2305,1));
        assertEquals(Action.PAUSE,choose(Cell.BLOCKED,Cell.CLEAR,1,2305));
        assertEquals(Action.PAUSE,choose(Cell.CLEAR,Cell.CLEAR,Double.NaN,0));
        assertEquals(Action.PAUSE,choose(null,Cell.CLEAR,0,0));
    }
    @Test void proposedSchedulesAreBoundedAndIndependent(){
        for(var person:ResidentPlans.Person.values()){
            var plan=ResidentPlans.tasks(person);
            assertEquals(0,plan.getFirst().start());
            for(int i=0;i<plan.size();i++){
                var a=plan.get(i);
                assertEquals(a,ResidentPlans.at(person,a.start()));
                assertEquals(a,ResidentPlans.at(person,a.start()-24000));
                int end=i+1==plan.size()?24000:plan.get(i+1).start();
                assertTrue(end>a.start());assertEquals(a,ResidentPlans.at(person,end-1));
                for(var b:plan){
                    int x=a.x()-b.x(),z=a.z()-b.z();assertTrue(x*x+z*z<=48*48);
                }
            }
        }
        assertNotEquals(ResidentPlans.at(ResidentPlans.Person.DOYUN,5500),
                ResidentPlans.at(ResidentPlans.Person.MIRU,5500));
    }
}
