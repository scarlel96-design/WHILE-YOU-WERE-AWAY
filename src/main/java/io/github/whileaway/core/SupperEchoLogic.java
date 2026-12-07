package io.github.whileaway.core;

/** A bounded presentation of service and closure, not a historical replay. */
public final class SupperEchoLogic {
    public static final int SHOW=32, TABLE=76, SIGNAL=124, CLOSE=168, TOTAL=212, RETRY=1200;
    public enum Cue { NONE, SHOW, TABLE, SIGNAL, CLOSE, COMPLETE, CANCEL }
    private SupperEchoLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==CLOSE)return Cue.CLOSE;
        if(age==SIGNAL)return Cue.SIGNAL;
        if(age==TABLE)return Cue.TABLE;
        if(age==SHOW)return Cue.SHOW;
        return Cue.NONE;
    }
}
