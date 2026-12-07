package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import io.github.whileaway.core.ShelterRecordLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Read original shelter records in loaded chunks. No placement or world writes. */
public final class ShelterObservation {
    public record Site(BlockPos origin,int turns){
        public BlockPos at(int x,int y,int z){
            return switch(turns){
                case 0 -> origin.offset(x,y,z);
                case 1 -> origin.offset(-z,y,x);
                case 2 -> origin.offset(-x,y,-z);
                case 3 -> origin.offset(z,y,-x);
                default -> throw new IllegalArgumentException("Invalid rotation");
            };
        }
        public BlockPos pending(){return at(1,2,7);}
        public BlockPos unverified(){return at(7,2,7);}
    }
    private ShelterObservation(){}
    private static boolean loaded(ServerLevel level,BlockPos pos){
        return level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null;
    }
    private static boolean sign(ServerLevel level,BlockPos pos,String... lines){
        if(!loaded(level,pos)||!(level.getBlockEntity(pos) instanceof SignBlockEntity s))return false;
        for(int i=0;i<lines.length;i++)
            if(!s.getFrontText().getMessage(i,false).getString().equals(lines[i]))return false;
        return true;
    }
    public static boolean intact(ServerLevel l,Site s){
        if(!sign(l,s.at(2,2,1),"04","귀환 휴게소","RETURN SHELTER")
                ||!sign(l,s.pending(),"03","06:10","CHECK PENDING","확인 보류")
                ||!sign(l,s.unverified(),"03","06:10","NOT VERIFIED","미확인"))return false;
        for(int z=0;z<=10;z++){
            var p=s.at(4,0,z);
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.POLISHED_ANDESITE)
                    ||!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir())return false;
        }
        return true;
    }
    public static Site inspect(ServerLevel l,BoundingBox box){
        // Accept both immutable original and pitched-roof revision.
        if(box.getYSpan()!=6&&box.getYSpan()!=8)return null;
        Site found=null;
        for(int t=0;t<4;t++){
            if(box.getXSpan()!=(t%2==0?9:11)||box.getZSpan()!=(t%2==0?11:9))continue;
            var s=new Site(new BlockPos(t==1||t==2?box.maxX():box.minX(),box.minY(),
                    t==2||t==3?box.maxZ():box.minZ()),t);
            if(!intact(l,s))continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
    public static int fact(Site s,BlockPos p){
        return s.pending().equals(p)?ShelterRecordLogic.PENDING:
                s.unverified().equals(p)?ShelterRecordLogic.UNVERIFIED:0;
    }
    public static Site locate(ServerLevel l,BlockPos clicked){
        if(!l.dimension().equals(Level.OVERWORLD)||!loaded(l,clicked)
                ||!(l.getBlockEntity(clicked) instanceof SignBlockEntity))return null;
        var type=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("return_shelter"));
        if(type==null)return null;
        Site found=null;
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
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
