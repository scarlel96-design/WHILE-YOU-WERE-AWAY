package io.github.whileaway.core;

/** Bounded client-only cart movement. The cart has no world or collision state. */
public final class ExcavationCartLogic {
    public static final int LIMIT=80;
    public static final int SOUND_START=10;
    private ExcavationCartLogic(){}
    public static boolean soundStarts(int age){return age==SOUND_START;}
    public static double along(int age){
        double t=Math.clamp((age-SOUND_START)/60.0,0,1);
        return 8-6*t*t*(3-2*t);
    }
}
