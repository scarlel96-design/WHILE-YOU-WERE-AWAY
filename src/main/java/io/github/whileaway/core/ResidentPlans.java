package io.github.whileaway.core;

import java.util.List;

/** Candidate ordinary schedules. These plans neither bind nor spawn canonical actors. */
public final class ResidentPlans {
    public enum Person { DOYUN, MIRU }
    public enum Activity { REST, CHECK_EQUIPMENT, WALK, WORKSHOP, COMPARE_RECORDS, REVIEW_MAP }
    public record Task(int start,Activity activity,int x,int z){}
    private static final List<Task> DOYUN=List.of(
        new Task(0,Activity.REST,61,68),
        new Task(2500,Activity.CHECK_EQUIPMENT,60,48),
        new Task(5500,Activity.WORKSHOP,60,45),
        new Task(10000,Activity.WALK,46,52),
        new Task(12500,Activity.REST,61,68));
    private static final List<Task> MIRU=List.of(
        new Task(0,Activity.REST,18,70),
        new Task(2500,Activity.COMPARE_RECORDS,18,46),
        new Task(6000,Activity.REVIEW_MAP,20,69),
        new Task(9500,Activity.WALK,31,56),
        new Task(13000,Activity.REST,18,70));
    private ResidentPlans(){}
    public static List<Task> tasks(Person p){
        return switch(p){case DOYUN->DOYUN;case MIRU->MIRU;};
    }
    public static Task at(Person p,long dayTime){
        long t=Math.floorMod(dayTime,24000);
        var plan=tasks(p);var selected=plan.getFirst();
        for(var next:plan){if(next.start()>t)break;selected=next;}
        return selected;
    }
}
