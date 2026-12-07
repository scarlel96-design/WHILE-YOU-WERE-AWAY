package io.github.whileaway.core;

/** A bounded return investigation, separate from the original collapse. */
public final class CollapseReturnLogic {
    public static final int DEPART=48, NEAR=12, WARNING=20, VISIBLE=60, TOTAL=100, RETRY=600;
    public enum Cue { NONE, APPEAR, RECOVER, COMPLETE, CANCEL }
    private CollapseReturnLogic(){}
    public static boolean departed(double distanceSquared){
        return Double.isFinite(distanceSquared)&&distanceSquared>=DEPART*DEPART;
    }
    public static boolean near(double distanceSquared){
        return Double.isFinite(distanceSquared)&&distanceSquared>=0&&distanceSquared<=NEAR*NEAR;
    }
    public static boolean canStart(long now,long last){
        return now>=0&&(last<0||(now>=last&&now-last>=RETRY))&&now<=Long.MAX_VALUE-TOTAL-1;
    }
    public static Cue step(long start,long last,long now,boolean valid){
        if(!valid||start<0||last<start||now<last||now-last>1)return Cue.CANCEL;
        if(now==last)return Cue.NONE;
        long age=now-start;
        if(age>TOTAL)return Cue.CANCEL;
        if(age==TOTAL)return Cue.COMPLETE;
        if(age==WARNING+VISIBLE)return Cue.RECOVER;
        if(age==WARNING)return Cue.APPEAR;
        return Cue.NONE;
    }
    public static boolean fragmentVisible(int age,int section){
        return (section==1||section==3||section==5)&&age>=0&&age<VISIBLE;
    }
    public static double fragmentRise(int age,int section){
        if(section!=1&&section!=3&&section!=5)throw new IllegalArgumentException("Invalid fragment");
        double t=Math.clamp(age/(double)VISIBLE,0,1);
        return 2+Math.abs(section-3)*.5+2*Math.sin(Math.PI*t);
    }
}
