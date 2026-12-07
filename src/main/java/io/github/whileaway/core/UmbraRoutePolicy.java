package io.github.whileaway.core;

/** Finite light-sensitive detour policy; no hidden-target memory. */
public final class UmbraRoutePolicy {
    public static final int REPATH=5, FLANK=3, FLANK_LIFE=30;
    public enum Route { DIRECT, LEFT, RIGHT }
    public record Offset(int x,int z){}
    private UmbraRoutePolicy(){}
    public static boolean canPursue(boolean approach,boolean sight,int light){
        return approach&&sight&&light>=0&&light<UmbraLogic.BRIGHT;
    }
    public static boolean mayRepath(long age,long last){
        return age>=0&&age<UmbraLogic.LIFE&&(last==-1||(last>=0&&age>=last&&age-last>=REPATH));
    }
    public static Route afterFailure(Route r){
        return switch(r){case DIRECT->Route.LEFT;case LEFT->Route.RIGHT;case RIGHT->Route.DIRECT;};
    }
    /** Use a cardinal perpendicular, avoiding diagonal growth. */
    public static Offset offset(Route r,int dx,int dz){
        if(r==Route.DIRECT)return new Offset(0,0);
        int side=r==Route.LEFT?1:-1;
        if(Math.abs((long)dx)>=Math.abs((long)dz))
            return new Offset(0,(dx<0?-1:1)*side*FLANK);
        return new Offset((dz<0?1:-1)*side*FLANK,0);
    }
    public static boolean keepFlank(long now,long start,double targetShiftSquared){
        return start>=0&&now>=start&&now<UmbraLogic.LIFE&&now-start<FLANK_LIFE
                &&Double.isFinite(targetShiftSquared)&&targetShiftSquared>=0&&targetShiftSquared<=4;
    }
}
