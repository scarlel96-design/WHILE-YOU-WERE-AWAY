package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Check authored surfaces and presentation volume without loading chunks. */
public final class TransferEchoSpace {
    private TransferEchoSpace(){}
    public static boolean clear(Level l,TransferObservation.Site s,Predicate<BlockPos> loaded){
        if(s==null||s.turns()<0||s.turns()>3)return false;
        for(int z=3;z<=5;z++){
            var p=s.at(11,1,z);
            if(l.isOutsideBuildHeight(p)||l.isOutsideBuildHeight(p.above(2))
                    ||!loaded.test(p)||!loaded.test(p.above())||!loaded.test(p.above(2)))return false;
            if(!l.getBlockState(p).is(Blocks.SMOOTH_STONE)||!l.getBlockState(p.above()).isAir()
                    ||!l.getBlockState(p.above(2)).isAir())return false;
        }
        var desk=s.at(4,1,3);var lectern=s.at(4,1,4);
        return !l.isOutsideBuildHeight(desk)&&!l.isOutsideBuildHeight(lectern)
                &&loaded.test(desk)&&loaded.test(lectern)&&l.getBlockState(desk).is(Blocks.CARTOGRAPHY_TABLE)
                &&l.getBlockState(lectern).is(Blocks.LECTERN);
    }
    public static boolean inRoom(TransferObservation.Site s,BlockPos p){
        if(s==null||s.turns()<0||s.turns()>3)return false;
        var center=s.at(7,1,6);
        long dx=Math.abs((long)p.getX()-center.getX()),dz=Math.abs((long)p.getZ()-center.getZ());
        boolean even=s.turns()%2==0;
        return dx<=(even?6:5)&&dz<=(even?5:6)&&p.getY()>=center.getY()&&p.getY()<=center.getY()+2;
    }
}
