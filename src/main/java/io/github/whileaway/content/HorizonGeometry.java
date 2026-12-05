package io.github.whileaway.content;

import io.github.whileaway.core.HorizonColumns;
import io.github.whileaway.core.HorizonEventLogic;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Minecraft adapter for the finite sky-only render volume. */
public final class HorizonGeometry {
    public static final int BASE_Y=HorizonColumns.BASE_Y, TOP_Y=HorizonColumns.TOP_Y;
    private HorizonGeometry(){}
    private static HorizonColumns.Column column(BlockPos p){
        return new HorizonColumns.Column(p.getX(),p.getY(),p.getZ());
    }
    private static BlockPos block(HorizonColumns.Column p){return new BlockPos(p.x(),p.y(),p.z());}
    public static BlockPos at(BlockPos origin,int turns,int across,int up,int forward){
        return block(HorizonColumns.at(column(origin),turns,across,up,forward));
    }
    public static boolean within(BlockPos origin,BlockPos pos){
        return origin.distSqr(pos)<=HorizonEventLogic.RADIUS*HorizonEventLogic.RADIUS;
    }
    public static boolean clear(Level level,BlockPos origin,int turns,Predicate<BlockPos> loaded){
        if(turns<0||turns>3||origin.getY()+TOP_Y>=level.getMaxBuildHeight()
                ||origin.getY()+BASE_Y<level.getMinBuildHeight())return false;
        return HorizonColumns.clear(column(origin),turns,p->loaded.test(block(p)),
                p->level.getHeight(Heightmap.Types.WORLD_SURFACE,p.x(),p.z()));
    }
}
