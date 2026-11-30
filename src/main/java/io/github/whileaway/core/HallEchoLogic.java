package io.github.whileaway.core;

/** Session-only spatial anomaly. All distances and timers are bounded. */
public final class HallEchoLogic {
    public enum Zone { OUTSIDE, END_A, END_B, ROOM, APPROACH }
    public enum Phase { IDLE, ENTERED, WARNED, ACTIVE, RECOVERY }
    public enum Cue { NONE, WARNING, START, STOP }
    public record State(Phase phase, long since, long cooldownUntil) {}
    public record Result(State state, Cue cue) {}
    public static final int ACTIVE_TICKS = 100;
    public static final int WARNING_TICKS = 40;
    public static final int VISIT_LIMIT = 1200;
    public static final int COOLDOWN = 6000;
    private HallEchoLogic() {}

    public static State initial() { return new State(Phase.IDLE, 0, 0); }

    public static Result cancel(State state) {
        return new Result(new State(Phase.IDLE, 0, state.cooldownUntil()),
                state.phase() == Phase.ACTIVE ? Cue.STOP : Cue.NONE);
    }

    public static Result step(State state, Zone zone, long now) {
        if (zone == Zone.OUTSIDE || (state.phase() != Phase.IDLE
                && (now < state.since() || now - state.since() > VISIT_LIMIT))) {
            return cancel(state);
        }
        boolean end = zone == Zone.END_A || zone == Zone.END_B;
        return switch (state.phase()) {
            case IDLE -> end && now >= state.cooldownUntil()
                    ? new Result(new State(Phase.ENTERED, now, state.cooldownUntil()), Cue.NONE)
                    : new Result(state, Cue.NONE);
            case ENTERED -> zone == Zone.ROOM && now - state.since() >= 20
                    ? new Result(new State(Phase.WARNED, now, now + COOLDOWN), Cue.WARNING)
                    : new Result(state, Cue.NONE);
            case WARNED -> end ? cancel(state)
                    : zone == Zone.APPROACH && now - state.since() >= WARNING_TICKS
                    ? new Result(new State(Phase.ACTIVE, now, state.cooldownUntil()), Cue.START)
                    : new Result(state, Cue.NONE);
            case ACTIVE -> end || now - state.since() >= ACTIVE_TICKS
                    ? new Result(new State(Phase.RECOVERY, now, state.cooldownUntil()), Cue.STOP)
                    : new Result(state, Cue.NONE);
            case RECOVERY -> end ? cancel(state) : new Result(state, Cue.NONE);
        };
    }

    /** Three overhead tiles descend smoothly and return. No collision state. */
    public static double tileHeight(double age) {
        double t = Math.clamp(age / ACTIVE_TICKS, 0, 1);
        return 5.75 - 1.55 * Math.sin(Math.PI * t) * Math.sin(Math.PI * t);
    }
}
