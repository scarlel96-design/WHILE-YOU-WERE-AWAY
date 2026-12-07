package io.github.whileaway.core;

/** A bounded visit to an existing passage. No story or world state. */
public final class PassageApproachLogic {
    public enum Phase { IDLE, ENTERED, UNSETTLED }
    public enum Zone { OUTSIDE, ENTRY, INSIDE, SIGN }
    public enum Cue { NONE, STEPS, RETURNED }
    public record State(Phase phase, long since, long cooldownUntil) {}
    public record Result(State state, Cue cue) {}

    public static final long MIN_TRAVEL = 20;
    public static final long VISIT_LIMIT = 1800;
    public static final long COOLDOWN = 6000;

    private PassageApproachLogic() {}

    public static State initial() { return new State(Phase.IDLE, 0, 0); }

    public static State cancel(State state) {
        return new State(Phase.IDLE, 0, state.cooldownUntil());
    }

    public static Result step(State state, Zone zone, long now) {
        if (zone == Zone.OUTSIDE || (state.phase() != Phase.IDLE
                && (now < state.since() || now - state.since() > VISIT_LIMIT))) {
            return new Result(cancel(state), Cue.NONE);
        }
        if (state.phase() == Phase.IDLE) {
            if (zone == Zone.ENTRY && now >= state.cooldownUntil()) {
                return new Result(new State(Phase.ENTERED, now, state.cooldownUntil()), Cue.NONE);
            }
        } else if (state.phase() == Phase.ENTERED) {
            if (zone == Zone.SIGN && now - state.since() >= MIN_TRAVEL) {
                return new Result(new State(Phase.UNSETTLED, now, now + COOLDOWN), Cue.STEPS);
            }
        } else if (zone == Zone.ENTRY && now - state.since() >= MIN_TRAVEL) {
            return new Result(cancel(state), Cue.RETURNED);
        }
        return new Result(state, Cue.NONE);
    }
}
