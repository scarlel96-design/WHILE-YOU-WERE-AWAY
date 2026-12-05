package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Read-only recognition of an existing rock alcove. Does not establish natural provenance. */
public final class DeepEchoSpace {
    private DeepEchoSpace(){}
    public static boolean rock(BlockState s){
        return s.is(Blocks.STONE)||s.is(Blocks.DEEPSLATE)||s.is(Blocks.TUFF)
                ||s.is(Blocks.ANDESITE)||s.is(Blocks.DIORITE)||s.is(Blocks.GRANITE);
    }
    public static BlockPos at(BlockPos origin,int turns,int across,int up,int forward){
        return HorizonGeometry.at(origin,turns,across,up,forward);
    }
    private static boolean solidRock(Level level,BlockPos p,Predicate<BlockPos> loaded){
        return loaded.test(p)&&rock(level.getBlockState(p))
                &&level.getBlockState(p).isCollisionShapeFullBlock(level,p);
    }
    public static boolean clear(Level level,BlockPos origin,int turns,Predicate<BlockPos> loaded){
        if(turns<0||turns>3||origin.getY()>0||origin.getY()-1<level.getMinBuildHeight())return false;
        return shapeClear(level,origin,turns,loaded);
    }
    /** Geometry check without the depth policy, also used in the test fixture. */
    public static boolean shapeClear(Level level,BlockPos origin,int turns,Predicate<BlockPos> loaded){
        if(turns<0||turns>3)return false;
        // Three visible columns, a second clear row, roof and rear rock face.
        for(int a=-1;a<=1;a++){
            for(int f=0;f<=1;f++){
                if(!solidRock(level,at(origin,turns,a,-1,f),loaded)
                        ||!solidRock(level,at(origin,turns,a,3,f),loaded))return false;
                for(int y=0;y<3;y++){
                    var p=at(origin,turns,a,y,f);
                    if(!loaded.test(p)||!level.getBlockState(p).isAir()||!level.getFluidState(p).isEmpty())
                        return false;
                }
            }
            for(int y=0;y<3;y++)
                if(!solidRock(level,at(origin,turns,a,y,2),loaded))return false;
        }
        return true;
    }
    public static boolean confirmedRemoval(Level level,BlockPos p,BlockState before,Predicate<BlockPos> loaded){
        return rock(before)&&loaded.test(p)&&level.getBlockState(p).isAir();
    }
    public static boolean observer(Level level,BlockPos p,Predicate<BlockPos> loaded){
        return p.getY()<=0&&loaded.test(p)&&!level.canSeeSky(p.above())
                &&level.getFluidState(p).isEmpty();
    }
}
