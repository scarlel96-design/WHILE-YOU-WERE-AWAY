package io.github.whileaway.core;

/** Bounded stationary observation and reverse-flow presentation. Times are server ticks. */
public final class BackflowLogic {
    public static final int WAIT_LIMIT=80, STILL=20, FLOW=64, RECOVERY=24, TOTAL=169, RETRY=1200;
    public enum Cue { NONE, BEGIN, REVERSE, SETTLE, COMPLETE, CANCEL }
    public record State(long start,long last,long flowStart,int streak){}
    public record Step(State state,Cue cue){}
    public record Point(double progress,double height){}
    private BackflowLogic(){}
    public static boolean canStart(long now,long last){
        return now>=0&&now<=Long.MAX_VALUE-TOTAL-1&&(last==-1||(last>=0&&now>=last&&now-last>=RETRY));
    }
    public static State begin(long now){return new State(now,now,-1,0);}
    public static Step step(State s,long now,boolean valid,boolean still){
        if(!valid||s.start()<0||s.last()<s.start()||now<s.last()||now-s.last()>1
                ||now-s.start()>=TOTAL)return new Step(s,Cue.CANCEL);
        if(now==s.last())return new Step(s,Cue.NONE);
        long flow=s.flowStart();int streak=s.streak();
        Cue cue=Cue.NONE;
        if(flow<0){
            if(now-s.start()>WAIT_LIMIT)return new Step(s,Cue.CANCEL);
            streak=still?streak+1:0;
            if(streak>=STILL){flow=now;cue=Cue.BEGIN;}
        }else{
            long age=now-flow;
            if(age==FLOW+RECOVERY)cue=Cue.COMPLETE;
            else if(age>FLOW+RECOVERY)return new Step(s,Cue.CANCEL);
            else if(age==FLOW)cue=Cue.SETTLE;
            else if(age==24)cue=Cue.REVERSE;
        }
        return new Step(new State(s.start(),now,flow,streak),cue);
    }
    /** Three staggered packets travel from outlet to inlet on a bounded arc. */
    public static Point point(long age,int stream){
        if(stream<0||stream>2||age<0||age>=FLOW)return null;
        long local=age-stream*12L;
        if(local<0||local>32)return null;
        double u=local/32.0;
        return new Point(u, .18+1.20*Math.sin(Math.PI*u));
    }
}
