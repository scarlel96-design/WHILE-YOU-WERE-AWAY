package io.github.whileaway.core;

/** Light-sensitive underground encounter. Brightness always takes priority over a strike. */
public final class UmbraLogic {
    public static final int LIFE=260, WARNING=50, WINDUP=24, BRIGHT=10, RETREAT=20, COOLDOWN=7200;
    public enum Phase { WARNING, APPROACH, WINDUP, END }
    public enum Cue { NONE, APPROACH, WINDUP, ESCAPE, HIT, END }
    public record State(Phase phase,int since,int bright,int last){}
    public record Result(State state,Cue cue){}
    private UmbraLogic(){}
    public static State initial(){return new State(Phase.WARNING,0,0,-1);}
    private static Result end(int age,Cue cue){return new Result(new State(Phase.END,age,0,age),cue);}
    public static Result step(State s,int age,boolean eligible,int light,boolean sight,boolean reach){
        if(s.phase()==Phase.END)return new Result(s,Cue.NONE);
        if(!eligible||age<0||age>=LIFE||age<s.since()||light<0||light>15
                ||(s.last()<0&&age>1)||(s.last()>=0&&age!=s.last()+1))return end(age,Cue.END);
        boolean bright=light>=BRIGHT;
        int count=bright?s.bright()+1:0;
        if(count>=RETREAT)return end(age,Cue.ESCAPE);
        return switch(s.phase()){
            case WARNING -> age>=WARNING?new Result(new State(Phase.APPROACH,age,count,age),Cue.APPROACH)
                    :new Result(new State(Phase.WARNING,s.since(),count,age),Cue.NONE);
            case APPROACH -> !bright&&sight&&reach?new Result(new State(Phase.WINDUP,age,count,age),Cue.WINDUP)
                    :new Result(new State(Phase.APPROACH,s.since(),count,age),Cue.NONE);
            case WINDUP -> bright||!sight||!reach?new Result(new State(Phase.APPROACH,age,count,age),Cue.NONE)
                    :age-s.since()>=WINDUP?end(age,Cue.HIT)
                    :new Result(new State(Phase.WINDUP,s.since(),count,age),Cue.NONE);
            case END -> new Result(s,Cue.NONE);
        };
    }
}
