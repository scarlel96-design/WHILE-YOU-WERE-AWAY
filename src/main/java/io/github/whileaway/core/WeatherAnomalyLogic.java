package io.github.whileaway.core;

/** Bounded observation sequence. Instrument readings do not drive physical weather. */
public final class WeatherAnomalyLogic {
    public static final int WARNING=40, RISE_END=100, RECOVERY=120, TOTAL=160, RETRY=1200;
    public enum Cue { NONE, RISE, HUSH, RECOVER, COMPLETE, CANCEL }
    private WeatherAnomalyLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==RECOVERY)return Cue.RECOVER;
        if(age==RISE_END)return Cue.HUSH;
        if(age==WARNING)return Cue.RISE;
        return Cue.NONE;
    }
    public static boolean pulse(long age){return age>=WARNING&&age<RISE_END&&(age-WARNING)%5==0;}
    public static double height(long age){
        return .3+2.2*Math.clamp((age-WARNING)/(double)(RISE_END-WARNING),0,1);
    }
}
