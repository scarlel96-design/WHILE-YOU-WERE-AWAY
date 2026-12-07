package io.github.whileaway.core;

/** Gaze inhibits movement and strikes. No hidden target pursuit or camera control. */
public final class AfterimageLogic {
    public static final int LIFE=240, WARNING=40, HOLD=40, WINDUP=24, COOLDOWN=7200;
    public static final double GAZE=.92;
    public static final int WINDUP_SOUND_GAP=20;
    public enum Phase { WARNING, APPROACH, STILL, WINDUP, END }
    public enum Cue { NONE, WINDUP, EVADE, HIT, END }
    public record State(Phase phase,int since,int watched,int last){}
    public record Result(State state,Cue cue){}
    private AfterimageLogic(){}
    /** Limit repeated audio, not attack warning text or state transitions. */
    public static boolean mayPlayWindup(int age,int last){
        return age>=WARNING&&age<LIFE&&(last==-1||(last>=WARNING&&age>=last&&age-last>=WINDUP_SOUND_GAP));
    }
    public static State initial(){return new State(Phase.WARNING,0,0,-1);}
    public static boolean watched(double dot,boolean sight){
        return sight&&Double.isFinite(dot)&&dot>=GAZE&&dot<=1.000001;
    }
    private static Result end(int age,Cue cue){return new Result(new State(Phase.END,age,0,age),cue);}
    private static Result phase(Phase p,State s,int age,int count,Cue cue){
        return new Result(new State(p,p==s.phase()?s.since():age,count,age),cue);
    }
    public static Result step(State s,int age,boolean valid,boolean sight,boolean watched,boolean reach){
        if(s.phase()==Phase.END)return new Result(s,Cue.NONE);
        if(!valid||age<0||age>=LIFE||age<s.since()||(s.last()<0&&age>1)
                ||(s.last()>=0&&age!=s.last()+1))return end(age,Cue.END);
        int count=watched&&sight?s.watched()+1:0;
        if(count>=HOLD)return end(age,Cue.EVADE);
        if(age<WARNING)return phase(Phase.WARNING,s,age,count,Cue.NONE);
        if(watched||!sight)return phase(Phase.STILL,s,age,count,Cue.NONE);
        if(s.phase()==Phase.WINDUP&&reach){
            if(age-s.since()>=WINDUP)return end(age,Cue.HIT);
            return phase(Phase.WINDUP,s,age,count,Cue.NONE);
        }
        if(reach)return phase(Phase.WINDUP,s,age,count,Cue.WINDUP);
        return phase(Phase.APPROACH,s,age,count,Cue.NONE);
    }
}
