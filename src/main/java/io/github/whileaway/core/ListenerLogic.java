package io.github.whileaway.core;

/** One bounded movement-sensitive encounter. Quiet is an explicit escape rule. */
public final class ListenerLogic {
    public static final int LIFE=240, WARNING=40, QUIET=30, WINDUP=20, COOLDOWN=6000;
    public enum Phase { WARNING, TRACK, WINDUP, END }
    public enum Cue { NONE, TRACK, WINDUP, EVADE, HIT, END }
    public record State(Phase phase,int since,int quiet,int last){}
    public record Result(State state,Cue cue){}
    private ListenerLogic(){}
    public static State initial(){return new State(Phase.WARNING,0,0,-1);}
    private static Result end(State s,int age,Cue cue){return new Result(new State(Phase.END,age,0,age),cue);}
    public static Result step(State s,int age,boolean eligible,boolean quiet,boolean visible,boolean reach){
        if(s.phase()==Phase.END)return new Result(s,Cue.NONE);
        if(!eligible||age<0||age>=LIFE||age<s.since()
                ||(s.last()<0&&age>1)||(s.last()>=0&&age!=s.last()+1))return end(s,age,Cue.END);
        int count=quiet?s.quiet()+1:0;
        if(count>=QUIET)return end(s,age,Cue.EVADE);
        // Crouched stationary players cannot be struck, even before quiet completes.
        return switch(s.phase()){
            case WARNING -> age>=WARNING?new Result(new State(Phase.TRACK,age,count,age),Cue.TRACK)
                    :new Result(new State(Phase.WARNING,s.since(),count,age),Cue.NONE);
            case TRACK -> !quiet&&visible&&reach?new Result(new State(Phase.WINDUP,age,count,age),Cue.WINDUP)
                    :new Result(new State(Phase.TRACK,s.since(),count,age),Cue.NONE);
            case WINDUP -> quiet||!visible||!reach?new Result(new State(Phase.TRACK,age,count,age),Cue.NONE)
                    :age-s.since()>=WINDUP?end(s,age,Cue.HIT)
                    :new Result(new State(Phase.WINDUP,s.since(),count,age),Cue.NONE);
            case END -> new Result(s,Cue.NONE);
        };
    }
}
