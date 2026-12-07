package io.github.whileaway.content;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** An unoccupied sight volume and a fixed interior wall in the EMPTY booth. */
public final class ShadowTraceSpace {
    private ShadowTraceSpace(){}
    public static BlockPos base(AnnexObservation.Site s){return s.at(11,2,8);}
    public static Vec3 target(AnnexObservation.Site s){
        var a=Vec3.atCenterOf(base(s));
        var b=Vec3.atCenterOf(s.at(12,2,8));
        return a.lerp(b,.47).add(0,.45,0);
    }
    public static boolean lit(Level l,AnnexObservation.Site s,Predicate<BlockPos> loaded){
        for(var p:new BlockPos[]{s.firstLamp(),s.secondLamp()})
            if(!loaded.test(p)||!l.getBlockState(p).is(Blocks.COPPER_BULB)
                    ||!l.getBlockState(p).getValue(BlockStateProperties.LIT))return false;
        return true;
    }
    /** Test occupancy only after the booth's loaded envelope has been validated. */
    public static boolean unoccupied(net.minecraft.server.level.ServerLevel l,AnnexObservation.Site s){
        var a=s.at(9,1,4);var b=s.at(11,4,10);
        var booth=new net.minecraft.world.phys.AABB(Math.min(a.getX(),b.getX()),Math.min(a.getY(),b.getY()),Math.min(a.getZ(),b.getZ()),
                Math.max(a.getX(),b.getX())+1,Math.max(a.getY(),b.getY())+1,Math.max(a.getZ(),b.getZ())+1);
        return l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,booth).isEmpty();
    }
    public static boolean clear(Level l,AnnexObservation.Site s,Predicate<BlockPos> loaded){
        if(s==null||s.turns()<0||s.turns()>3)return false;
        for(int z=7;z<=9;z++)for(int y=1;y<=4;y++){
            var wall=s.at(12,y,z);
            if(!loaded.test(wall)||!l.getBlockState(wall).is(y==1?Blocks.POLISHED_ANDESITE:Blocks.WHITE_CONCRETE))return false;
            for(int x=9;x<=11;x++){
                var p=s.at(x,y,z);
                if(!loaded.test(p)||!l.getBlockState(p).isAir())return false;
            }
        }
        for(int z=5;z<=9;z++)for(int y=2;y<=3;y++){
            var p=s.at(8,y,z);
            if(!loaded.test(p)||!l.getBlockState(p).is(Blocks.GLASS))return false;
        }
        return lit(l,s,loaded);
    }
}
