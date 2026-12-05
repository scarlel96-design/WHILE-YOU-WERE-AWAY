package io.github.whileaway.content;

import io.github.whileaway.core.HorizonEventLogic;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** A finite sky-only render volume. Check every horizontal column before presentation. */
public final class HorizonGeometry {
    public static final int BASE_Y=22, TOP_Y=49, HALF_DEPTH=3;
    private HorizonGeometry(){}
    public static BlockPos at(BlockPos origin,int turns,int across,int up,int forward){
        return switch(turns){
            case 0 -> origin.offset(across,up,forward);
            case 1 -> origin.offset(-forward,up,across);
            case 2 -> origin.offset(-across,up,-forward);
            case 3 -> origin.offset(forward,up,-across);
            default -> throw new IllegalArgumentException("Invalid rotation");
        };
    }
    public static boolean within(BlockPos origin,BlockPos pos){
        return origin.distSqr(pos)<=HorizonEventLogic.RADIUS*HorizonEventLogic.RADIUS;
    }
    /** No chunk is requested until its loaded predicate passes. */
    public static boolean clear(Level level,BlockPos origin,int turns,Predicate<BlockPos> loaded){
        if(turns<0||turns>3||origin.getY()+TOP_Y>=level.getMaxBuildHeight()
                ||origin.getY()+BASE_Y<level.getMinBuildHeight())return false;
        return clearColumns(origin,turns,loaded,p->level.getHeight(Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ()));
    }
    static boolean clearColumns(BlockPos origin,int turns,Predicate<BlockPos> loaded,java.util.function.ToIntFunction<BlockPos> height){
        for(int a=-HorizonEventLogic.HALF_SPAN;a<=HorizonEventLogic.HALF_SPAN;a++)
            for(int d=-HALF_DEPTH;d<=HALF_DEPTH;d++){
                var p=at(origin,turns,a,BASE_Y,HorizonEventLogic.DISTANCE+d);
                if(!loaded.test(p)||height.applyAsInt(p)>=p.getY()-2)
                    return false;
            }
        return true;
    }
}
