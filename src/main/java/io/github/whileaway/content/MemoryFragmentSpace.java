package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Three-column nonphysical gate in the archive's existing central aisle. */
public final class MemoryFragmentSpace {
    private MemoryFragmentSpace(){}
    public static BlockPos center(DispatchObservation.Site s){return s.at(6,1,6);}
    public static boolean clear(Level l,DispatchObservation.Site s,Predicate<BlockPos> loaded){
        if(s==null||s.turns()<0||s.turns()>3)return false;
        for(int x=5;x<=7;x++){
            var p=s.at(x,1,6);var floor=p.below();
            if(l.isOutsideBuildHeight(floor)||!loaded.test(floor)
                    ||!l.getBlockState(floor).isCollisionShapeFullBlock(l,floor))return false;
            for(int y=0;y<3;y++){
                var at=p.above(y);
                if(l.isOutsideBuildHeight(at)||!loaded.test(at)||!l.getBlockState(at).isAir())return false;
            }
        }
        return l.getBlockState(center(s).below()).is(Blocks.POLISHED_ANDESITE);
    }
}
