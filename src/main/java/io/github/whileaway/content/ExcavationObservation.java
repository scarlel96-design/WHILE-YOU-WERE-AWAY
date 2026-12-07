package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Recognize original records and clear interior without writing or requesting chunks. */
public final class ExcavationObservation {
    public record Site(BlockPos origin,int turns){
        public BlockPos at(int x,int y,int z){return HorizonGeometry.at(origin,turns,x,y,z);}
        public BlockPos stopped(){return at(1,2,6);}
        public BlockPos absent(){return at(7,2,6);}
    }
    private ExcavationObservation(){}
    public static boolean inside(Site s,BlockPos p){
        if(s.turns()<0||s.turns()>3)return false;
        var delta=p.subtract(s.origin());
        var local=HorizonGeometry.at(BlockPos.ZERO,(4-s.turns())%4,delta.getX(),delta.getY(),delta.getZ());
        return local.getX()>=1&&local.getX()<=7&&local.getY()>=1&&local.getY()<=3
                &&local.getZ()>=1&&local.getZ()<=9;
    }
    public static boolean loaded(ServerLevel l,BlockPos p){
        return l.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;
    }
    private static boolean sign(Level l,BlockPos p,Predicate<BlockPos> loaded,String... lines){
        if(!loaded.test(p)||!(l.getBlockEntity(p) instanceof SignBlockEntity s))return false;
        for(int i=0;i<lines.length;i++)if(!s.getFrontText().getMessage(i,false).getString().equals(lines[i]))return false;
        return true;
    }
    public static boolean intact(Level l,Site s,Predicate<BlockPos> loaded){
        if(s.turns()<0||s.turns()>3)return false;
        if(!sign(l,s.at(2,2,1),loaded,"05","폐굴착실","EXCAVATION")
                ||!sign(l,s.stopped(),loaded,"SHIFT 05","3 STRIKES","STOPPED","작업 중지")
                ||!sign(l,s.absent(),loaded,"SHIFT 05","4 STRIKES","NO CREW","작업자 없음"))return false;
        for(int x=3;x<=5;x++)for(int z=0;z<=10;z++){
            var floor=s.at(x,0,z);
            if(!loaded.test(floor)||!l.getBlockState(floor).is(Blocks.POLISHED_DEEPSLATE))return false;
            for(int y=1;y<=3;y++){
                var p=s.at(x,y,z);
                if(!loaded.test(p)||!l.getBlockState(p).isAir()||!l.getFluidState(p).isEmpty())return false;
            }
        }
        return true;
    }
    public static Site inspect(ServerLevel l,BoundingBox box){
        if(box.getYSpan()!=6)return null;
        Site found=null;
        for(int t=0;t<4;t++){
            if(box.getXSpan()!=(t%2==0?9:11)||box.getZSpan()!=(t%2==0?11:9))continue;
            var s=new Site(new BlockPos(t==1||t==2?box.maxX():box.minX(),box.minY(),
                    t==2||t==3?box.maxZ():box.minZ()),t);
            if(!intact(l,s,p->loaded(l,p)))continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
    public static int fact(Site s,BlockPos p){return s.stopped().equals(p)?1:s.absent().equals(p)?2:0;}
    public static Site locate(ServerLevel l,BlockPos clicked){
        if(!l.dimension().equals(Level.OVERWORLD)||!loaded(l,clicked)
                ||!(l.getBlockEntity(clicked) instanceof SignBlockEntity))return null;
        var type=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("abandoned_excavation"));
        if(type==null)return null;
        Site found=null;
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            var chunk=l.getChunkSource().getChunkNow((clicked.getX()>>4)+x,(clicked.getZ()>>4)+z);
            if(chunk==null)continue;
            var start=chunk.getStartForStructure(type);
            if(start==null||!start.isValid()||start.getPieces().size()!=1)continue;
            var box=start.getPieces().getFirst().getBoundingBox();
            if(!box.isInside(clicked))continue;
            var s=inspect(l,box);
            if(s==null||fact(s,clicked)==0)continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
}
