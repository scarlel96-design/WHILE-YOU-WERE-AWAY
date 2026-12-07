package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Read an intact waterworks in loaded chunks only. */
public final class WaterworksObservation {
    public record Site(BlockPos origin,int turns){
        public BlockPos at(int x,int y,int z){return HorizonGeometry.at(origin,turns,x,y,z);}
        public BlockPos first(){return at(1,2,3);}
        public BlockPos second(){return at(9,2,7);}
        public BlockPos inlet(){return at(2,1,4);}
        public BlockPos outlet(){return at(8,1,6);}
    }
    private WaterworksObservation(){}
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
        if(!sign(l,s.at(2,2,1),"W-03","용수 관리소","WATER","WORKS")
                ||!sign(l,s.first(),"W-03","INLET 3","06:20","유입 3")
                ||!sign(l,s.second(),"W-03","OUTLET 1","06:20","배출 1"))return false;
        for(int x=4;x<=6;x++)for(int z=0;z<11;z++){
            var p=s.at(x,0,z);
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.POLISHED_ANDESITE)
                    ||!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir()||!l.getBlockState(p.above(3)).isAir())return false;
        }
        return true;
    }
    /** Read the real vanilla vessel. Empty is zero; other contents are invalid. */
    public static int level(ServerLevel l,BlockPos p){
        if(!loaded(l,p))return -1;
        var state=l.getBlockState(p);
        if(state.is(Blocks.CAULDRON))return 0;
        if(!state.is(Blocks.WATER_CAULDRON))return -1;
        return state.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL);
    }
    public static boolean equipment(ServerLevel l,Site s){
        return level(l,s.inlet())>=0&&level(l,s.outlet())>=0;
    }
    public static boolean matches(ServerLevel l,Site s){
        return intact(l,s)&&level(l,s.inlet())==3&&level(l,s.outlet())==1;
    }
    /** Keep all presentation cells loaded and free of added blocks. */
    public static boolean flowClear(ServerLevel l,Site s){
        if(!matches(l,s))return false;
        for(int x=2;x<=8;x++)for(int z=4;z<=6;z++){
            var p=s.at(x,1,z);
            if(!loaded(l,p))return false;
            if(!p.equals(s.inlet())&&!p.equals(s.outlet())&&!l.getBlockState(p).isAir())return false;
            if(!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir())return false;
        }
        return true;
    }
    public static Site inspect(ServerLevel l,BoundingBox box){
        if(box.getXSpan()!=11||box.getYSpan()!=8||box.getZSpan()!=11)return null;
        Site found=null;
        for(int t=0;t<4;t++){
            var s=new Site(new BlockPos(t==1||t==2?box.maxX():box.minX(),box.minY(),
                    t==2||t==3?box.maxZ():box.minZ()),t);
            if(!intact(l,s)||!equipment(l,s))continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
    public static int fact(Site s,BlockPos p){return s.first().equals(p)?1:s.second().equals(p)?2:0;}
    public static boolean target(Site s,BlockPos p){return fact(s,p)!=0||s.inlet().equals(p)||s.outlet().equals(p);}
    public static Site locate(ServerLevel l,BlockPos p){
        if(!l.dimension().equals(Level.OVERWORLD)||!loaded(l,p))return null;
        if(!(l.getBlockEntity(p) instanceof SignBlockEntity)&&level(l,p)<0)return null;
        var type=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("waterworks"));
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
