package io.github.whileaway.core;

/** A single warned bite. The owner can surface, retreat, or break sight. */
public final class SiltjawLogic {
    public static final int ARM_DELAY=220, ARM_LIMIT=1200, LIFE=260, WARNING=50, WINDUP=30, LOST=20;
    public static final double SPEED=.11, REACH_SQUARED=5.0625;
    public enum Phase { WARNING, GLIDE, WINDUP, WITHDRAW, END }
    public enum Cue { NONE, WARN_BITE, HIT, ESCAPE, EXPIRE }
    public record State(Phase phase,int since,int last,int lost){}
    public record Result(State state,Cue cue){}
    private SiltjawLogic(){}
    public static State initial(){return new State(Phase.WARNING,0,-1,0);}
    public static boolean armed(long now,long at){return at>=0&&now>=at&&now-at>=ARM_DELAY&&now-at<=ARM_LIMIT;}
    public static boolean expired(long now,long at){return at<0||now<at||now-at>ARM_LIMIT;}
    private static Result end(int age,Cue cue){return new Result(new State(Phase.END,age,age,0),cue);}
    private static Result phase(State s,Phase p,int age,int lost,Cue cue){
        return new Result(new State(p,p==s.phase()?s.since():age,age,lost),cue);
    }
    public static Result step(State s,int age,boolean valid,boolean submerged,boolean sight,boolean reach){
        if(s.phase()==Phase.END)return new Result(s,Cue.NONE);
        if(!valid||age<0||age>=LIFE||age<s.since()||(s.last()<0&&age>1)||(s.last()>=0&&age!=s.last()+1))
            return end(age,Cue.EXPIRE);
        if(s.phase()==Phase.WITHDRAW){
            if(age-s.since()>=20||!submerged)return end(age,Cue.EXPIRE);
            return phase(s,Phase.WITHDRAW,age,0,Cue.NONE);
        }
        if(!submerged)return end(age,Cue.ESCAPE);
        int lost=sight?0:s.lost()+1;
        if(lost>=LOST)return end(age,Cue.ESCAPE);
        if(age<WARNING)return phase(s,Phase.WARNING,age,lost,Cue.NONE);
        if(!sight||!reach)return phase(s,Phase.GLIDE,age,lost,Cue.NONE);
        if(s.phase()!=Phase.WINDUP)return phase(s,Phase.WINDUP,age,0,Cue.WARN_BITE);
        if(age-s.since()>=WINDUP)return phase(s,Phase.WITHDRAW,age,0,Cue.HIT);
        return phase(s,Phase.WINDUP,age,0,Cue.NONE);
    }
    public static double advance(double current,double target){
        if(!Double.isFinite(current)||!Double.isFinite(target)||Math.abs(current)>3||Math.abs(target)>3)
            throw new IllegalArgumentException("outside track");
        return Math.max(-3,Math.min(3,current+Math.max(-SPEED,Math.min(SPEED,target-current))));
    }
}
