package io.github.whileaway.core;

/** Three moving nonphysical rail cars inside the previously certified collapse volume. */
public final class EmptyTrainLogic {
    public static final int WARNING=40, VISIBLE=120, RECOVERY=40, TOTAL=200, RETRY=1200;
    public static final int CARS=3, CAR_LENGTH=7, GAP=1, BASE_Y=24, FRONT_Z=56;
    public enum Cue { NONE, APPEAR, SILENCE, COMPLETE, CANCEL }
    private EmptyTrainLogic(){}
    public static boolean dusk(long time){
        long t=Math.floorMod(time,24000);return t>=11000&&t<13000;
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
        if(age==WARNING+VISIBLE)return Cue.SILENCE;
        if(age==WARNING)return Cue.APPEAR;
        return Cue.NONE;
    }
    public static double x(int age,int car){
        if(car<0||car>=CARS)throw new IllegalArgumentException("Invalid carriage");
        return -24+25*Math.clamp(age/(double)(VISIBLE-1),0,1)+car*(CAR_LENGTH+GAP);
    }
    public static boolean visible(int age,int car){
        return car>=0&&car<CARS&&age>=0&&age<VISIBLE&&age<VISIBLE-8*(CARS-1-car);
    }
}
