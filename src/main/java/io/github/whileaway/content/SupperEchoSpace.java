package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Exact authored table surfaces and free presentation volume. */
public final class SupperEchoSpace {
    private SupperEchoSpace(){}
    public static boolean clear(Level l,KitchenObservation.Site s,Predicate<BlockPos> loaded){
        if(s==null||s.turns()<0||s.turns()>3)return false;
        for(int x:new int[]{3,11})for(int z=8;z<=10;z++){
            var p=s.at(x,2,z);
            if(l.isOutsideBuildHeight(p.above())||!loaded.test(p)||!loaded.test(p.above()))return false;
            var state=l.getBlockState(p);
            if(!state.is(Blocks.DARK_OAK_SLAB)||state.getValue(SlabBlock.TYPE)!=SlabType.BOTTOM
                    ||state.getValue(SlabBlock.WATERLOGGED)||!l.getBlockState(p.above()).isAir())return false;
        }
        return true;
    }
    public static boolean inRoom(KitchenObservation.Site s,BlockPos p){
        var center=s.at(7,1,7);
        return Math.abs((long)p.getX()-center.getX())<=6&&Math.abs((long)p.getZ()-center.getZ())<=6
                &&p.getY()>=center.getY()&&p.getY()<=center.getY()+2;
    }
}
