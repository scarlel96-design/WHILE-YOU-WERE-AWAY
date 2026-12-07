package io.github.whileaway.core;

/** Bounded server timeline for an optional distant environmental event. */
public final class HorizonEventLogic {
    public static final int WARNING=60, ACTIVE=180, RECOVERY=60, TOTAL=WARNING+ACTIVE+RECOVERY;
    public static final int COOLDOWN=6000, RADIUS=16, DISTANCE=48, HALF_SPAN=32;
    public enum Phase { WARNING, ACTIVE, RECOVERY, END }
    public record State(Phase phase,long started,long sampled) {}
    private HorizonEventLogic(){}
    public static State start(long now){return new State(Phase.WARNING,now,now);}
    public static boolean canStart(long now,long last){
        return now>=0&&(last<0||(now>=last&&now-last>=COOLDOWN));
    }
    public static State step(State s,long now,boolean eligible){
        if(s.phase()==Phase.END)return s;
        if(!eligible||now<s.started()||now<s.sampled()||now-s.sampled()>1)
            return new State(Phase.END,s.started(),now);
        long age=now-s.started();
        Phase next=age>=TOTAL?Phase.END:age>=WARNING+ACTIVE?Phase.RECOVERY:
                age>=WARNING?Phase.ACTIVE:Phase.WARNING;
        return new State(next,s.started(),now);
    }
    public static boolean completed(State s,long now,boolean eligible){
        return eligible&&s.phase()==Phase.RECOVERY&&now>=s.sampled()
                &&now-s.sampled()<=1&&now>=s.started()&&now-s.started()>=TOTAL;
    }
    public static double lift(double age,int segment){
        double u=Math.max(0,Math.min(1,age/ACTIVE));
        return 10*Math.sin(Math.PI*u)+4*Math.sin(Math.PI*u)*Math.sin(segment*.8+u*Math.PI*2);
    }
}
