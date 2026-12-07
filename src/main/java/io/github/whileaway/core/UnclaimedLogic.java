package io.github.whileaway.core;

/** Bounded turn-away and return-gaze sequence. All times are server ticks. */
public final class UnclaimedLogic {
    public static final int WAIT=30, LAST_OFFER=110, VISIBLE=70, STARE=6, RECOVERY=20, TOTAL=201, RETRY=1200;
    public enum Cue { NONE, SHOW, HIDE, COMPLETE, CANCEL }
    public record State(long start,long last,long shown,long seen,int streak){}
    public record Step(State state,Cue cue){}
    private UnclaimedLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static State begin(long now){return new State(now,now,-1,-1,0);}
    public static Step step(State s,long now,boolean valid,boolean inRange,double gaze){
        if(!valid||s.start()<0||s.last()<s.start()||now<s.last()||now-s.last()>1
                ||now-s.start()>=TOTAL||!Double.isFinite(gaze))
            return new Step(s,Cue.CANCEL);
        if(now==s.last())return new Step(s,Cue.NONE);
        long age=now-s.start();
        long shown=s.shown(),seen=s.seen();int streak=s.streak();
        Cue cue=Cue.NONE;
        if(seen>=0){
            if(now-seen>=RECOVERY)cue=Cue.COMPLETE;
        }else if(shown>=0){
            if(!inRange||now-shown>=VISIBLE)return new Step(s,Cue.CANCEL);
            streak=gaze>=.92?streak+1:0;
            if(streak>=STARE){seen=now;cue=Cue.HIDE;}
        }else{
            if(age>LAST_OFFER)return new Step(s,Cue.CANCEL);
            if(age>=WAIT&&inRange&&gaze<=.20){shown=now;cue=Cue.SHOW;}
        }
        return new Step(new State(s.start(),now,shown,seen,streak),cue);
    }
}
