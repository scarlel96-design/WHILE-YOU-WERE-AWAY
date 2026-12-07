package io.github.whileaway.core;

/** Fixed private encounter timeline. No catch-up cues after a skipped tick. */
public final class PostEchoLogic {
    public static final int FIRST=30, SECOND=70, THIRD=105, TOTAL=140, RETRY=1200;
    public enum Cue { NONE, LEFT, RIGHT, CENTER, COMPLETE, CANCEL }
    private PostEchoLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==FIRST)return Cue.LEFT;
        if(age==SECOND)return Cue.RIGHT;
        if(age==THIRD)return Cue.CENTER;
        return Cue.NONE;
    }
}
