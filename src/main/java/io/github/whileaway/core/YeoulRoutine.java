package io.github.whileaway.core;

/** A settled resident's ordinary day. No campaign facts or world writes. */
public final class YeoulRoutine {
    public enum Task {
        HOME(0,0,2,0),
        MORNING_WALK(0,-6,2,-8),
        APPROACH(2,-4,2,0),
        LIGHT(1,0,2,0),
        WORKSHOP(22,-24,26,-34),
        REST(-1,1,3,4),
        EVENING_WALK(3,-4,2,0);
        public final int dx,dz,lookX,lookZ;
        Task(int dx,int dz,int lookX,int lookZ){
            this.dx=dx;this.dz=dz;this.lookX=lookX;this.lookZ=lookZ;
        }
    }
    private YeoulRoutine(){}
    public static Task at(long dayTime){
        long t=Math.floorMod(dayTime,24000);
        if(t<2000)return Task.HOME;
        if(t<5000)return Task.MORNING_WALK;
        if(t<7500)return Task.APPROACH;
        if(t<10000)return Task.LIGHT;
        if(t<11500)return Task.WORKSHOP;
        if(t<13000)return Task.REST;
        if(t<15000)return Task.EVENING_WALK;
        return Task.HOME;
    }
}
