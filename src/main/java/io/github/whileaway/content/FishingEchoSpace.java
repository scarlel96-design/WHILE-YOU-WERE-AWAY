package io.github.whileaway.content;

import io.github.whileaway.core.FishingEchoLogic;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Validate a two-deep source-water line and air above it, without loading chunks. */
public final class FishingEchoSpace {
    public record Line(BlockPos center,int turns){
        public BlockPos at(int across){return HorizonGeometry.at(center,turns,across,0,0);}
    }
    private FishingEchoSpace(){}
    public static boolean water(Level l,BlockPos p,Predicate<BlockPos> loaded){
        if(l.isOutsideBuildHeight(p)||l.isOutsideBuildHeight(p.below())||l.isOutsideBuildHeight(p.above())
                ||!loaded.test(p)||!loaded.test(p.below())||!loaded.test(p.above()))return false;
        return l.getBlockState(p).is(Blocks.WATER)&&l.getFluidState(p).isSource()
                &&l.getBlockState(p.below()).is(Blocks.WATER)&&l.getFluidState(p.below()).isSource()
                &&l.getBlockState(p.above()).isAir();
    }
    public static BlockPos surface(Level l,BlockPos hook,Predicate<BlockPos> loaded){
        if(water(l,hook,loaded))return hook.immutable();
        return water(l,hook.below(),loaded)?hook.below():null;
    }
    public static Line propose(BlockPos player,BlockPos hook){
        if(player==null||hook==null||player.distSqr(hook)<16||player.distSqr(hook)>81)return null;
        int turns=FishingEchoLogic.forward((long)hook.getX()-player.getX(),(long)hook.getZ()-player.getZ());
        if(turns<0)return null;
        return new Line(HorizonGeometry.at(hook,turns,0,0,4),turns);
    }
    public static boolean clear(Level l,Line line,Predicate<BlockPos> loaded){
        if(line==null||line.turns()<0||line.turns()>3)return false;
        for(int i=-3;i<=3;i++)if(!water(l,line.at(i),loaded))return false;
        return true;
    }
    public static boolean separate(Line line,BlockPos hook){
        if(line==null||hook==null||line.turns()<0||line.turns()>3)return false;
        for(int i=-3;i<=3;i++)if(line.at(i).distSqr(hook)<9)return false;
        return true;
    }
}
