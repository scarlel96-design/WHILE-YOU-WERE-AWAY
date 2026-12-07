package io.github.whileaway.core;

/** Fixed optional clue. No random roll, hostile state or audio. */
public final class ShadowTraceLogic {
    public static final int WAIT=120, GAZE=16, VISIBLE=40, RECOVERY=20, TOTAL=181, RETRY=1200, RECORD_LIMIT=1200;
    public enum Cue { NONE, SHOW, HIDE, COMPLETE, CANCEL }
    public record State(long start,long last,long shown,int streak){}
    public record Step(State state,Cue cue){}
    private ShadowTraceLogic(){}
    public static State begin(long now){return new State(now,now,-1,0);}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static Step step(State s,long now,boolean valid,boolean gaze){
        if(!valid||s.start()<0||s.last()<s.start()||now<s.last()||now-s.last()>1||now-s.start()>=TOTAL)
            return new Step(s,Cue.CANCEL);
        if(now==s.last())return new Step(s,Cue.NONE);
        long shown=s.shown();int streak=s.streak();Cue cue=Cue.NONE;
        if(shown<0){
            if(now-s.start()>WAIT)return new Step(s,Cue.CANCEL);
            streak=gaze?streak+1:0;
            if(streak>=GAZE){shown=now;cue=Cue.SHOW;}
        }else{
            long age=now-shown;
            if(age==VISIBLE+RECOVERY)cue=Cue.COMPLETE;
            else if(age==VISIBLE)cue=Cue.HIDE;
            else if(age>VISIBLE+RECOVERY)return new Step(s,Cue.CANCEL);
        }
        return new Step(new State(s.start(),now,shown,streak),cue);
    }
    public static boolean recordWindow(long now,long at){
        return at>=0&&now>=at&&now-at<=RECORD_LIMIT;
    }
}
