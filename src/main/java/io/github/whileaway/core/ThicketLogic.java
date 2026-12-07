package io.github.whileaway.core;

/** Short pursuit. Quiet crouching and broken sight are distinct escape routes. */
public final class ThicketLogic {
    public static final int LIFE=280, WARNING=40, QUIET=40, LOST=60, WINDUP=24, ARM_DELAY=220, ARM_LIMIT=900;
    public enum Phase { WARNING, PURSUE, LISTEN, WINDUP, END }
    public enum Cue { NONE, WINDUP, EVADE, HIT, END }
    public record State(Phase phase,int since,int quiet,int lost,int last){}
    public record Result(State state,Cue cue){}
    private ThicketLogic(){}
    public static State initial(){return new State(Phase.WARNING,0,0,0,-1);}
    public static boolean armed(long now,long at){
        return at>=0&&now>=at&&now-at>=ARM_DELAY&&now-at<=ARM_LIMIT;
    }
    public static boolean expired(long now,long at){return at<0||now<at||now-at>ARM_LIMIT;}
    public static int escapeMethod(State prior,boolean quiet,boolean sight){
        return (quiet&&prior.quiet()>=QUIET-1?1:0)|(!sight&&prior.lost()>=LOST-1?2:0);
    }
    private static Result end(int age,Cue cue){return new Result(new State(Phase.END,age,0,0,age),cue);}
    private static Result phase(Phase p,State s,int age,int quiet,int lost,Cue cue){
        return new Result(new State(p,p==s.phase()?s.since():age,quiet,lost,age),cue);
    }
    public static Result step(State s,int age,boolean valid,boolean sight,boolean quiet,boolean reach){
        if(s.phase()==Phase.END)return new Result(s,Cue.NONE);
        if(!valid||age<0||age>=LIFE||age<s.since()||(s.last()<0&&age>1)
                ||(s.last()>=0&&age!=s.last()+1))return end(age,Cue.END);
        int q=quiet?s.quiet()+1:0, lost=sight?0:s.lost()+1;
        if(q>=QUIET||lost>=LOST)return end(age,Cue.EVADE);
        if(age<WARNING)return phase(Phase.WARNING,s,age,q,lost,Cue.NONE);
        if(quiet||!sight)return phase(Phase.LISTEN,s,age,q,lost,Cue.NONE);
        if(s.phase()==Phase.WINDUP&&reach){
            if(age-s.since()>=WINDUP)return end(age,Cue.HIT);
            return phase(Phase.WINDUP,s,age,q,lost,Cue.NONE);
        }
        if(reach)return phase(Phase.WINDUP,s,age,q,lost,Cue.WINDUP);
        return phase(Phase.PURSUE,s,age,q,lost,Cue.NONE);
    }
}
