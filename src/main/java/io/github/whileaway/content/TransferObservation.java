package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Read an intact transfer station in loaded chunks only. */
public final class TransferObservation {
    public record Site(BlockPos origin,int turns){
        public BlockPos at(int x,int y,int z){return HorizonGeometry.at(origin,turns,x,y,z);}
        public BlockPos first(){return at(1,2,4);}
        public BlockPos second(){return at(13,2,5);}
        public BlockPos third(){return at(1,2,10);}
        public BlockPos entry(){return at(5,1,2);}
        public BlockPos exit(){return at(5,1,10);}
    }
    private TransferObservation(){}
    private static boolean loaded(ServerLevel l,BlockPos p){
        return l.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;
    }
    private static boolean sign(ServerLevel l,BlockPos p,String... lines){
        if(!loaded(l,p)||!(l.getBlockEntity(p) instanceof SignBlockEntity s))return false;
        for(int i=0;i<lines.length;i++)if(!s.getFrontText().getMessage(i,false).getString().equals(lines[i]))return false;
        return true;
    }
    public static boolean intact(ServerLevel l,Site s){
        if(s.turns()<0||s.turns()>3)return false;
        if(!sign(l,s.at(3,2,1),"T-05","인계 연락소","TRANSFER","OFFICE")
                ||!sign(l,s.first(),"T-05","ROUTE B","INTAKE 4","인계 4")
                ||!sign(l,s.second(),"T-05","BATCH T5","HOLD 2","보류 2")
                ||!sign(l,s.third(),"T-05","BATCH T5","DEST UNSET","목적지 미기입"))return false;
        for(int x=6;x<=8;x++)for(int z=0;z<13;z++){
            var p=s.at(x,0,z);
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.POLISHED_ANDESITE)
                    ||!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir()||!l.getBlockState(p.above(3)).isAir())return false;
        }
        return true;
    }
    /** Check both marked thresholds and the clear current route. */
    public static boolean markers(ServerLevel l,Site s){
        for(int x:new int[]{5,9})for(int z:new int[]{2,10}){
            var p=s.at(x,1,z);
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.BLUE_TERRACOTTA))return false;
        }
        return true;
    }
    public static Site inspect(ServerLevel l,BoundingBox box){
        if(box.getYSpan()!=9||!((box.getXSpan()==13&&box.getZSpan()==15)||(box.getXSpan()==15&&box.getZSpan()==13)))return null;
        Site found=null;
        for(int t=0;t<4;t++){
            if(t%2==0&&box.getXSpan()!=15||t%2==1&&box.getXSpan()!=13)continue;
            var s=new Site(new BlockPos(t==1||t==2?box.maxX():box.minX(),box.minY(),
                    t==2||t==3?box.maxZ():box.minZ()),t);
            if(!intact(l,s)||!markers(l,s))continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
    public static int fact(Site s,BlockPos p){return s.first().equals(p)?1:s.second().equals(p)?2:s.third().equals(p)?4:0;}
    public static boolean target(Site s,BlockPos p){return fact(s,p)!=0||s.entry().equals(p)||s.exit().equals(p);}
    public static Site locate(ServerLevel l,BlockPos p){
        if(!l.dimension().equals(Level.OVERWORLD)||!loaded(l,p))return null;
        if(!(l.getBlockEntity(p) instanceof SignBlockEntity)&&!l.getBlockState(p).is(Blocks.BLUE_TERRACOTTA))return null;
        var type=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("transfer_station"));
        if(type==null)return null;
        Site found=null;
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            var chunk=l.getChunkSource().getChunkNow((p.getX()>>4)+dx,(p.getZ()>>4)+dz);
            if(chunk==null)continue;
            var start=chunk.getStartForStructure(type);
            if(start==null||!start.isValid()||start.getPieces().size()!=1)continue;
            var box=start.getPieces().getFirst().getBoundingBox();
            if(!box.isInside(p))continue;
            var s=inspect(l,box);
            if(s==null||!target(s,p))continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
}
