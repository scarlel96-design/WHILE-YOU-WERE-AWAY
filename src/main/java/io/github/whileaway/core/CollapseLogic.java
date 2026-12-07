package io.github.whileaway.core;

import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Bounded visual collapse. All coordinates refer to a nonphysical sky volume. */
public final class CollapseLogic {
    public static final int WARNING=40, ACTIVE=160, RECOVERY=40, TOTAL=WARNING+ACTIVE+RECOVERY;
    public static final int FRACTURE=WARNING+24, SECTIONS=7, SPAN=49, DISTANCE=56;
    public static final int BASE=36, MAX_DROP=22, MIN_Y=BASE-MAX_DROP, MAX_Y=48;
    public static final int HALF_WIDTH=25, HALF_DEPTH=6, RADIUS=16, DEPARTURE=64, COOLDOWN=6000;
    public enum Cue { NONE, APPEAR, FRACTURE, RECOVER, COMPLETE, CANCEL }
    private CollapseLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&(last<0||(now>=last&&now-last>=COOLDOWN))&&now<=Long.MAX_VALUE-TOTAL-1;
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==WARNING+ACTIVE)return Cue.RECOVER;
        if(age==FRACTURE)return Cue.FRACTURE;
        if(age==WARNING)return Cue.APPEAR;
        return Cue.NONE;
    }
    public static int fallStart(int section){
        if(section<0||section>=SECTIONS)throw new IllegalArgumentException("Invalid section");
        return 24+Math.abs(section-3)*17;
    }
    public static double drop(int age,int section){
        double t=Math.clamp((age-fallStart(section))/65.0,0,1);
        return MAX_DROP*t*t;
    }
    public static boolean visible(int age,int section){
        return age>=0&&age<ACTIVE&&age<fallStart(section)+65;
    }
    public static boolean clear(HorizonColumns.Column origin,int turns,
            Predicate<HorizonColumns.Column> loaded,ToIntFunction<HorizonColumns.Column> height){
        if(turns<0||turns>3)return false;
        for(int x=-HALF_WIDTH;x<=HALF_WIDTH;x++)for(int z=-HALF_DEPTH;z<=HALF_DEPTH;z++){
            var p=HorizonColumns.at(origin,turns,x,MIN_Y,DISTANCE+z);
            if(!loaded.test(p)||height.applyAsInt(p)>=p.y()-2)return false;
        }
        return true;
    }
}
