package io.github.whileaway.core;

/** One follow-up after a fresh departure and return. All durations are server ticks. */
public final class HomeEchoLogic {
    public static final int SAMPLE=20,DWELL=6,ARM_LIMIT=24000,MIN_DELAY=400,APPEAR=28,HIDE=88,TOTAL=112,RECORD_LIMIT=1200;
    public record Return(boolean departed,int dwell){}
    public enum Cue { NONE, SHOW, HIDE, COMPLETE, CANCEL }
    private HomeEchoLogic(){}
    public static Return empty(){return new Return(false,0);}
    public static Return sample(Return r,double distance,boolean sheltered){
        if(!Double.isFinite(distance)||distance<0)return empty();
        if(distance>=1024)return new Return(true,0);
        if(!r.departed()||distance>36||!sheltered)return new Return(r.departed(),0);
        return new Return(true,Math.min(DWELL,r.dwell()+1));
    }
    public static boolean expired(long now,long at){
        return at<0||now<at||now-at>ARM_LIMIT;
    }
    public static boolean ready(Return r,long now,long at){
        return !expired(now,at)&&now-at>=MIN_DELAY&&r.departed()&&r.dwell()>=DWELL;
    }
    public static boolean recordWindow(long now,long at,double distance){
        return at>=0&&now>=at&&now-at<=RECORD_LIMIT&&Double.isFinite(distance)&&distance>=0&&distance<=36;
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==HIDE)return Cue.HIDE;
        if(age==APPEAR)return Cue.SHOW;
        return Cue.NONE;
    }
}
