package io.github.whileaway.core;

/** Pure priority selector for ordinary residents. No ownership, IO or chunk loading. */
public final class ResidentDecision {
    public static final int MAX_DISTANCE=48;
    public enum Cell { CLEAR, BLOCKED, UNLOADED }
    public enum Action { TASK, HOME, PAUSE }
    private ResidentDecision(){}
    private static boolean inRange(double d){
        return Double.isFinite(d)&&d>=0&&d<=MAX_DISTANCE*MAX_DISTANCE;
    }
    public static Action choose(Cell task,Cell home,double taskDistanceSquared,double homeDistanceSquared){
        if(task==null||home==null||!Double.isFinite(taskDistanceSquared)||taskDistanceSquared<0
                ||!Double.isFinite(homeDistanceSquared)||homeDistanceSquared<0)return Action.PAUSE;
        if(task==Cell.CLEAR&&inRange(taskDistanceSquared))return Action.TASK;
        if(home==Cell.CLEAR&&inRange(homeDistanceSquared))return Action.HOME;
        return Action.PAUSE;
    }
}
