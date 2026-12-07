package io.github.whileaway.core;

/** Bounded client-only cart movement. The cart has no world or collision state. */
public final class ExcavationCartLogic {
    public static final int LIMIT=80;
    private ExcavationCartLogic(){}
    public static double along(int age){
        double t=Math.clamp((age-10)/60.0,0,1);
        return 8-6*t*t*(3-2*t);
    }
}
