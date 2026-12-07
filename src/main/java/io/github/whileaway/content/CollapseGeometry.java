package io.github.whileaway.content;

import io.github.whileaway.core.CollapseLogic;
import io.github.whileaway.core.HorizonColumns;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Read-only guard for the entire swept visual volume. */
public final class CollapseGeometry {
    private CollapseGeometry(){}
    private static BlockPos pos(HorizonColumns.Column p){return new BlockPos(p.x(),p.y(),p.z());}
    public static boolean clear(Level l,BlockPos o,int turns,Predicate<BlockPos> loaded){
        if(o.getY()+CollapseLogic.MAX_Y>=l.getMaxBuildHeight()
                ||o.getY()+CollapseLogic.MIN_Y<l.getMinBuildHeight())return false;
        return CollapseLogic.clear(new HorizonColumns.Column(o.getX(),o.getY(),o.getZ()),turns,
                p->loaded.test(pos(p)),p->l.getHeight(Heightmap.Types.WORLD_SURFACE,p.x(),p.z()));
    }
    public static boolean within(BlockPos o,BlockPos p){
        return o.distSqr(p)<=CollapseLogic.RADIUS*CollapseLogic.RADIUS;
    }
    public static boolean departed(BlockPos site,BlockPos p){
        long dx=(long)site.getX()-p.getX(),dz=(long)site.getZ()-p.getZ();
        return dx*dx+dz*dz>=CollapseLogic.DEPARTURE*CollapseLogic.DEPARTURE;
    }
}
