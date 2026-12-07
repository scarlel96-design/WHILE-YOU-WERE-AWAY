package io.github.whileaway.core;

/** Tick-exact private dispatch echo. Cancel on discontinuity. */
public final class DispatchEchoLogic {
    public static final int REPLY=40, ABSENT=76, RECOVERY=110, TOTAL=140, COOLDOWN=6000;
    public enum Cue { NONE, REPLY, ABSENT, RECOVERY, COMPLETE, CANCEL }
    private DispatchEchoLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&(last<0||(now>=last&&now-last>=COOLDOWN))
                &&now<=Long.MAX_VALUE-TOTAL-1;
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==RECOVERY)return Cue.RECOVERY;
        if(age==ABSENT)return Cue.ABSENT;
        if(age==REPLY)return Cue.REPLY;
        return Cue.NONE;
    }
}
