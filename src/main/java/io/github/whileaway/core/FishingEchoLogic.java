package io.github.whileaway.core;

/** Session-local dwell and finite waterline presentation. Never controls a fishing hook. */
public final class FishingEchoLogic {
    public static final int SAMPLE=20, DWELL=240, TOTAL=220, RETRY=12000;
    public static final int FIRST=24, FULL=96, FADE=144, LAST_PULSE=168;
    public record Wait(long start,long last){}
    public enum Cue { NONE, LINE, WRONG, FADE, COMPLETE, CANCEL }
    private FishingEchoLogic(){}
    public static Wait sample(Wait w,long now,boolean same){
        if(now<0)return null;
        if(w==null||!same||w.start()<0||w.last()<w.start()||now<w.last()||now-w.last()!=SAMPLE)
            return new Wait(now,now);
        return new Wait(w.start(),now);
    }
    public static boolean ready(Wait w){
        return w!=null&&w.start()>=0&&w.last()>=w.start()&&w.last()-w.start()>=DWELL;
    }
    public static boolean dusk(long dayTime){
        long t=Math.floorMod(dayTime,24000);return t>=11500&&t<=22000;
    }
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-EncounterTempo.REST-1
                &&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    /** South, west, north, east. Choose the dominant horizontal cast direction. */
    public static int forward(long dx,long dz){
        if(dx==0&&dz==0)return -1;
        double ax=Math.abs((double)dx),az=Math.abs((double)dz);
        return az>=ax?(dz>=0?0:2):(dx<0?1:3);
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;if(age>TOTAL)return Cue.CANCEL;
        return switch((int)age){
            case FIRST->Cue.LINE;case FULL->Cue.WRONG;case FADE->Cue.FADE;case TOTAL->Cue.COMPLETE;default->Cue.NONE;
        };
    }
    /** Pulse every eight ticks. Expand symmetrically to seven cells, then contract. */
    public static int extent(long age){
        if(age<FIRST||age>LAST_PULSE||(age-FIRST)%8!=0)return -1;
        if(age>=FADE)return (int)((LAST_PULSE-age)/8);
        return Math.min(3,(int)((age-FIRST)/24));
    }
}
