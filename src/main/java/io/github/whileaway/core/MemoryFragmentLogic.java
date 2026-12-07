package io.github.whileaway.core;

/** Read-only recollection of the opening route, separate from historical proof. */
public final class MemoryFragmentLogic {
    public static final int SHOW=24,GAP=70,VOICE=112,RECOVER=168,TOTAL=192,RETRY=1200;
    public enum Cue { NONE, SHOW, GAP, VOICE, RECOVER, COMPLETE, CANCEL }
    private MemoryFragmentLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==RECOVER)return Cue.RECOVER;
        if(age==VOICE)return Cue.VOICE;
        if(age==GAP)return Cue.GAP;
        if(age==SHOW)return Cue.SHOW;
        return Cue.NONE;
    }
}
