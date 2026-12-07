package io.github.whileaway.core;

/** Bounded encounter decision, independent of canonical actors and pressure pulses. */
public final class FoldedFigureLogic {
    public static final int LIFE=100, WARNING=40, WINDUP=20;
    public enum Phase { WAITING, WARNING, APPROACH, WINDUP, FINISHED }
    public enum Cue { NONE, WARN, WINDUP, HIT, END }
    public record State(Phase phase,int since) {}
    public record Result(State state,Cue cue) {}
    private FoldedFigureLogic() {}
    public static State initial(){return new State(Phase.WAITING,0);}
    private static Result end(){return new Result(new State(Phase.FINISHED,0),Cue.END);}

    public static Result step(State s,int age,boolean eligible,boolean inside,boolean visible,boolean reach){
        if(s.phase()==Phase.FINISHED)return new Result(s,Cue.NONE);
        if(!eligible || age<0 || age>=LIFE || age<s.since())return end();
        if(s.phase()!=Phase.WAITING && (!inside || !visible))return end();
        return switch(s.phase()){
            case WAITING -> inside && visible
                    ? new Result(new State(Phase.WARNING,age),Cue.WARN) : new Result(s,Cue.NONE);
            case WARNING -> age-s.since()>=WARNING
                    ? new Result(new State(Phase.APPROACH,age),Cue.NONE) : new Result(s,Cue.NONE);
            case APPROACH -> reach ? new Result(new State(Phase.WINDUP,age),Cue.WINDUP)
                    : new Result(s,Cue.NONE);
            case WINDUP -> !reach ? end() : age-s.since()>=WINDUP
                    ? new Result(new State(Phase.FINISHED,age),Cue.HIT) : new Result(s,Cue.NONE);
            case FINISHED -> new Result(s,Cue.NONE);
        };
    }
}
