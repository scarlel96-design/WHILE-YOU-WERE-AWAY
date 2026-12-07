package io.github.whileaway.core;

/** A single warned pressure pulse during one active hall anomaly. */
public final class HallPressureLogic {
    public static final int SAMPLE_TICKS=10;
    public static final int GRACE_TICKS=40;
    public static final float MIN_HEALTH=8.0f;
    public static final float DAMAGE=2.0f;

    public enum Phase { READY, WARNED, RESOLVED }
    public enum Cue { NONE, WARNING, STRIKE, EVADED }
    public record State(Phase phase,long since,long lastSample) {}
    public record Result(State state,Cue cue) {}

    private HallPressureLogic() {}

    public static State initial() { return new State(Phase.READY,0,0); }
    private static State resolved() { return new State(Phase.RESOLVED,0,0); }

    /** A missed sample, loss of eligibility, or retreat permanently resolves this pulse. */
    public static Result step(State state,boolean eligible,boolean inside,long now) {
        if (state.phase()==Phase.RESOLVED) return new Result(state,Cue.NONE);
        if (!eligible) return new Result(resolved(),Cue.NONE);
        if (state.phase()==Phase.READY) {
            if (!inside) return new Result(state,Cue.NONE);
            return new Result(new State(Phase.WARNED,now,now),Cue.WARNING);
        }
        if (!inside) return new Result(resolved(),Cue.EVADED);
        if (now<=state.lastSample() || now-state.lastSample()>SAMPLE_TICKS) {
            return new Result(resolved(),Cue.NONE);
        }
        if (now-state.since()>=GRACE_TICKS) return new Result(resolved(),Cue.STRIKE);
        return new Result(new State(Phase.WARNED,state.since(),now),Cue.NONE);
    }

    /** The visible yellow perimeter is included. Both side aisles are excluded. */
    public static boolean inside(int across,int along,int height) {
        return Math.abs(across)<=3 && Math.abs(along)<=2 && height>=1 && height<=3;
    }

    public static boolean healthEligible(float health) {
        return Float.isFinite(health) && health>=MIN_HEALTH;
    }
}
