package io.github.whileaway.core;

/** A single bounded visual discrepancy. No game-state or damage authority. */
public final class AnnexParadoxLogic {
    public static final int LIMIT=160, OBSERVE=12, LOOK_AWAY=10, COOLDOWN=1200;
    public enum Gaze { LEFT, RIGHT, NEITHER, BLOCKED }
    public enum Phase { FIRST, FIRST_SEEN, SECOND, SECOND_SEEN, END }
    public record State(Phase phase,int consecutive,int age) {}
    private AnnexParadoxLogic(){}
    public static State initial(){return new State(Phase.FIRST,0,0);}
    public static State end(State s){return new State(Phase.END,0,s.age());}
    public static boolean canOffer(long now,long previous){
        return previous<0 || (now>=previous && now-previous>=COOLDOWN);
    }

    public static State tick(State s,boolean eligible,Gaze gaze){
        if(s.phase()==Phase.END)return s;
        if(!eligible || s.age()+1>=LIMIT)return end(s);
        int age=s.age()+1;
        int count=s.consecutive()+1;
        return switch(s.phase()){
            case FIRST -> gaze!=Gaze.LEFT?new State(Phase.FIRST,0,age):
                    count>=OBSERVE?new State(Phase.FIRST_SEEN,0,age):new State(Phase.FIRST,count,age);
            case FIRST_SEEN -> gaze!=Gaze.NEITHER?new State(Phase.FIRST_SEEN,0,age):
                    count>=LOOK_AWAY?new State(Phase.SECOND,0,age):new State(Phase.FIRST_SEEN,count,age);
            case SECOND -> gaze!=Gaze.RIGHT?new State(Phase.SECOND,0,age):
                    count>=OBSERVE?new State(Phase.SECOND_SEEN,0,age):new State(Phase.SECOND,count,age);
            case SECOND_SEEN -> gaze!=Gaze.NEITHER?new State(Phase.SECOND_SEEN,0,age):
                    count>=LOOK_AWAY?new State(Phase.END,0,age):new State(Phase.SECOND_SEEN,count,age);
            case END -> s;
        };
    }

    /** 0 = left booth, 1 = right booth, -1 = not visible. */
    public static int booth(State s){
        return switch(s.phase()){
            case FIRST,FIRST_SEEN -> 0;
            case SECOND,SECOND_SEEN -> 1;
            case END -> -1;
        };
    }
}
