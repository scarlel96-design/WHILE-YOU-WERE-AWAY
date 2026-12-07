package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** A replica fits inside an empty column on the player's side of the real door. */
public final class HomeEchoSpace {
    private HomeEchoSpace(){}
    public static BlockPos replica(ThresholdSpace.Door door){
        return door.lower().relative(door.inside(),2);
    }
    public static boolean clear(Level l,ThresholdSpace.Door door,BlockPos player,Predicate<BlockPos> loaded){
        if(door==null||!door.equals(ThresholdSpace.inspect(l,door.lower(),player,loaded)))return false;
        var at=replica(door);
        if(at.distSqr(player)<4||at.distSqr(player)>25)return false;
        var floor=at.below();
        if(l.isOutsideBuildHeight(floor)||!loaded.test(floor)||!l.getBlockState(floor).isCollisionShapeFullBlock(l,floor))return false;
        for(int y=0;y<=2;y++){
            var p=at.above(y);
            if(l.isOutsideBuildHeight(p)||!loaded.test(p)||!l.getBlockState(p).isAir())return false;
        }
        return ThresholdSpace.roof(l,at,loaded);
    }
}
