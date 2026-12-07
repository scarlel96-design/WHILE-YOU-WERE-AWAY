package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Restrict all movement to a surveyed open-water strip. */
public final class SiltjawSpace {
    private SiltjawSpace(){}
    public static boolean clear(Level l,FishingEchoSpace.Line line,Predicate<BlockPos> loaded){
        if(line==null||line.turns()<0||line.turns()>3)return false;
        for(int a=-5;a<=5;a++)for(int f=-2;f<=2;f++){
            var at=HorizonGeometry.at(line.center(),line.turns(),a,0,f);
            if(!FishingEchoSpace.water(l,at,loaded)||!l.canSeeSky(at.above()))return false;
        }
        return true;
    }
    public static Vec3 at(FishingEchoSpace.Line line,double across){
        var c=line.center();var axis=line.at(1).subtract(c);
        return new Vec3(c.getX()+.5+axis.getX()*across,c.getY()-.85,c.getZ()+.5+axis.getZ()*across);
    }
    public static double project(FishingEchoSpace.Line line,Vec3 p){
        var c=line.center();var axis=line.at(1).subtract(c);
        return Math.max(-3,Math.min(3,(p.x-c.getX()-.5)*axis.getX()+(p.z-c.getZ()-.5)*axis.getZ()));
    }
}
