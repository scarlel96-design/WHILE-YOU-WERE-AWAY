package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Read-only checks for a bed, roof and real closed wooden doorway. */
public final class ThresholdSpace {
    public record Door(BlockPos lower,BlockState state,Direction inside){}
    private ThresholdSpace(){}
    private static boolean available(Level l,BlockPos p,Predicate<BlockPos> loaded){
        return !l.isOutsideBuildHeight(p)&&loaded.test(p);
    }
    public static boolean bed(Level l,BlockPos p,Predicate<BlockPos> loaded){
        if(!available(l,p,loaded))return false;
        var b=l.getBlockState(p);
        if(!(b.getBlock() instanceof BedBlock))return false;
        var facing=b.getValue(BedBlock.FACING);var part=b.getValue(BedBlock.PART);
        var other=p.relative(part==BedPart.FOOT?facing:facing.getOpposite());
        if(!available(l,other,loaded))return false;
        var o=l.getBlockState(other);
        return o.is(b.getBlock())&&o.getValue(BedBlock.FACING)==facing&&o.getValue(BedBlock.PART)!=part;
    }
    public static boolean roof(Level l,BlockPos p,Predicate<BlockPos> loaded){
        for(int y=2;y<=5;y++){
            var q=p.above(y);
            if(!available(l,q,loaded))return false;
            if(l.getBlockState(q).isCollisionShapeFullBlock(l,q))return true;
        }
        return false;
    }
    private static boolean air(Level l,BlockPos p,Predicate<BlockPos> loaded){
        return available(l,p,loaded)&&available(l,p.above(),loaded)
                &&l.getBlockState(p).isAir()&&l.getBlockState(p.above()).isAir();
    }
    public static Door inspect(Level l,BlockPos lower,BlockPos player,Predicate<BlockPos> loaded){
        if(!available(l,lower,loaded)||!available(l,lower.above(),loaded))return null;
        var s=l.getBlockState(lower);
        if(!s.is(BlockTags.WOODEN_DOORS)||!(s.getBlock() instanceof DoorBlock)
                ||s.getValue(DoorBlock.HALF)!=DoubleBlockHalf.LOWER||s.getValue(DoorBlock.OPEN))return null;
        if(!s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER).equals(l.getBlockState(lower.above())))return null;
        var f=s.getValue(DoorBlock.FACING);
        long dot=(long)(player.getX()-lower.getX())*f.getStepX()+(long)(player.getZ()-lower.getZ())*f.getStepZ();
        if(dot==0)return null;
        var inside=dot>0?f:f.getOpposite();
        var in=lower.relative(inside);var out=lower.relative(inside.getOpposite());
        if(!air(l,in,loaded)||!air(l,out,loaded)||!air(l,out.relative(inside.getOpposite()),loaded))return null;
        if(!roof(l,in,loaded)||!roof(l,player,loaded))return null;
        return new Door(lower.immutable(),s,inside);
    }
    public static Door find(Level l,BlockPos player,Predicate<BlockPos> loaded){
        Door best=null;double distance=26;
        for(int y=-1;y<=1;y++)for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
            var at=player.offset(x,y,z);
            double d=at.distSqr(player);if(d>=distance)continue;
            var door=inspect(l,at,player,loaded);
            if(door!=null){best=door;distance=d;}
        }
        return best;
    }
}
