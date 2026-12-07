package io.github.whileaway.core;

/** Bounded route anomaly. It does not represent a historical head count. */
public final class MusterEchoLogic {
    public static final int FIRST=28, MID=52, FAR=80, REPLY=116, RETURN=144, SILENCE=172, TOTAL=216, RETRY=1200;
    public enum Cue { NONE, FIRST, MID, FAR, REPLY, RETURN, SILENCE, COMPLETE, CANCEL }
    private MusterEchoLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-EncounterTempo.REST-1
                &&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==SILENCE)return Cue.SILENCE;
        if(age==RETURN)return Cue.RETURN;
        if(age==REPLY)return Cue.REPLY;
        if(age==FAR)return Cue.FAR;
        if(age==MID)return Cue.MID;
        if(age==FIRST)return Cue.FIRST;
        return Cue.NONE;
    }
}
