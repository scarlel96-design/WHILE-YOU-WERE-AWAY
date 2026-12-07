package io.github.whileaway.core;

/** A finite presentation, not authenticated historical evidence. */
public final class TransferEchoLogic {
    public static final int SHOW=36, RISE=84, REPLY=120, FALL=152, HIDE=184, TOTAL=228, RETRY=1200;
    public enum Cue { NONE, SHOW, RISE, REPLY, FALL, HIDE, COMPLETE, CANCEL }
    private TransferEchoLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-EncounterTempo.REST-1
                &&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        return switch((int)age){
            case SHOW->Cue.SHOW;case RISE->Cue.RISE;case REPLY->Cue.REPLY;
            case FALL->Cue.FALL;case HIDE->Cue.HIDE;case TOTAL->Cue.COMPLETE;default->Cue.NONE;
        };
    }
    /** Phase transitions only within the same presentation token. */
    public static boolean accepts(int previous,int next){
        return previous>=0&&previous<=3&&next>=1&&next<=3&&next==previous+1;
    }
}
