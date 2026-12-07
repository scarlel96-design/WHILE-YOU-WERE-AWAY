package io.github.whileaway.core;

/** Repeated departures and returns, followed by a bounded nonhostile event. */
public final class ThresholdLogic {
    public static final int SAMPLE=20, DWELL=6, RETURNS=2, FIRST=32, SECOND=68, TOTAL=104, RETRY=18000;
    public record Habit(int returns,int dwell,boolean departed){}
    public enum Cue { NONE, KNOCK, INSIDE, COMPLETE, CANCEL }
    private ThresholdLogic(){}
    public static Habit empty(){return new Habit(0,0,false);}
    public static Habit sample(Habit h,double distance,boolean sheltered){
        if(!Double.isFinite(distance)||distance<0)return empty();
        if(distance>=1024&&h.dwell()>=DWELL)return new Habit(h.returns(),0,true);
        if(distance>36||!sheltered)return new Habit(h.returns(),h.departed()?0:h.dwell()>=DWELL?DWELL:0,h.departed());
        int dwell=Math.min(DWELL,h.dwell()+1);
        if(h.departed()&&dwell>=DWELL)return new Habit(Math.min(RETURNS,h.returns()+1),dwell,false);
        return new Habit(h.returns(),dwell,h.departed());
    }
    public static boolean ready(Habit h){return h.returns()>=RETURNS&&h.dwell()>=DWELL&&!h.departed();}
    public static boolean night(long day){long t=Math.floorMod(day,24000);return t>=12500&&t<=21000;}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==SECOND)return Cue.INSIDE;
        if(age==FIRST)return Cue.KNOCK;
        return Cue.NONE;
    }
}
