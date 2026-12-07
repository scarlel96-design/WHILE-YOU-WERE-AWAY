package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Read-only woodland gap, with real natural ground and standing tree evidence. */
public final class ForestEchoSpace {
    private ForestEchoSpace(){}
    public static boolean ground(Level l,BlockPos p,Predicate<BlockPos> loaded){
        if(!loaded.test(p)||p.getY()<=l.getMinBuildHeight()||p.getY()+4>=l.getMaxBuildHeight())return false;
        var b=l.getBlockState(p.below());
        return (b.is(Blocks.GRASS_BLOCK)||b.is(Blocks.DIRT)||b.is(Blocks.PODZOL)||b.is(Blocks.COARSE_DIRT))
                &&l.getBlockState(p).isAir()&&l.getBlockState(p.above()).isAir();
    }
    public static boolean tree(Level l,BlockPos p,Predicate<BlockPos> loaded){
        if(!loaded.test(p)||p.getY()+3>=l.getMaxBuildHeight())return false;
        return l.getBlockState(p).is(BlockTags.LOGS)&&l.getBlockState(p.above()).is(BlockTags.LOGS)
                &&(l.getBlockState(p.above(2)).is(BlockTags.LOGS)||l.getBlockState(p.above(2)).is(BlockTags.LEAVES));
    }
    public static boolean clear(Level l,BlockPos origin,int turns,Predicate<BlockPos> loaded){
        if(turns<0||turns>3)return false;
        for(int x=-1;x<=1;x++){
            var p=HorizonGeometry.at(origin,turns,x,0,0);
            if(!ground(l,p,loaded))return false;
            for(int y=2;y<=3;y++)if(!l.getBlockState(p.above(y)).isAir())return false;
        }
        return tree(l,HorizonGeometry.at(origin,turns,-2,0,0),loaded)
                ||tree(l,HorizonGeometry.at(origin,turns,2,0,0),loaded);
    }
}
