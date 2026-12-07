package io.github.whileaway.core;

/** Sample ordinary walking, then wait for a stop. All times are server ticks. */
public final class ForestEchoLogic {
    public static final int SAMPLE=10, WALK_SAMPLES=12, STOP_SAMPLES=2, WAIT_SAMPLES=8;
    public static final int FIRST=16, SECOND=36, APPEAR=56, HIDE=96, TOTAL=120, RETRY=7200;
    public record Walk(int moving,int stopped,int waiting){}
    public enum Cue { NONE, FIRST, SECOND, APPEAR, HIDE, COMPLETE, CANCEL }
    private ForestEchoLogic(){}
    public static Walk empty(){return new Walk(0,0,0);}
    public static Walk sample(Walk w,double distance,boolean valid){
        if(!valid||!Double.isFinite(distance)||distance<0||distance>4)return empty();
        if(w.moving()<WALK_SAMPLES){
            return distance>=.8?new Walk(w.moving()+1,0,0):empty();
        }
        if(w.waiting()>=WAIT_SAMPLES)return empty();
        return new Walk(WALK_SAMPLES,distance<=.12?w.stopped()+1:0,w.waiting()+1);
    }
    public static boolean ready(Walk w){return w.moving()==WALK_SAMPLES&&w.stopped()>=STOP_SAMPLES;}
    public static boolean dusk(long dayTime){
        long t=Math.floorMod(dayTime,24000);return t>=11500&&t<=16000;
    }
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==HIDE)return Cue.HIDE;
        if(age==APPEAR)return Cue.APPEAR;
        if(age==SECOND)return Cue.SECOND;
        if(age==FIRST)return Cue.FIRST;
        return Cue.NONE;
    }
}
