package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Read an intact weather station in loaded chunks only. */
public final class WeatherObservation {
    public record Site(BlockPos origin,int turns){
        public BlockPos at(int x,int y,int z){return HorizonGeometry.at(origin,turns,x,y,z);}
        public BlockPos first(){return at(1,2,5);}
        public BlockPos second(){return at(11,2,8);}
        public BlockPos detector(){return at(10,2,9);}
    }
    private WeatherObservation(){}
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
        if(!sign(l,s.at(3,2,1),"07","기상 관측소","WEATHER","STATION")
                ||!sign(l,s.first(),"07","18:10","SKY CLEAR","맑음")
                ||!sign(l,s.second(),"07","18:10","NO READING","관측 없음"))return false;
        for(int z=0;z<13;z++){
            var p=s.at(6,0,z);
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.POLISHED_ANDESITE)
                    ||!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir())return false;
        }
        return true;
    }
    public static Site inspect(ServerLevel l,BoundingBox box){
        if(box.getXSpan()!=13||box.getYSpan()!=9||box.getZSpan()!=13)return null;
        Site found=null;
        for(int t=0;t<4;t++){
            var s=new Site(new BlockPos(t==1||t==2?box.maxX():box.minX(),box.minY(),
                    t==2||t==3?box.maxZ():box.minZ()),t);
            if(!intact(l,s))continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
    /** Real detector output. -1 denotes changed or unavailable equipment, not zero light. */
    public static int detectorPower(ServerLevel l,Site s){
        if(s==null||s.turns()<0||s.turns()>3)return -1;
        var p=s.detector();
        if(!loaded(l,p)||!l.getBlockState(p.below()).is(Blocks.SPRUCE_PLANKS))return -1;
        var state=l.getBlockState(p);
        if(!state.is(Blocks.DAYLIGHT_DETECTOR)||state.getValue(BlockStateProperties.INVERTED))return -1;
        return state.getValue(BlockStateProperties.POWER);
    }
    public static boolean roomClear(ServerLevel l,Site s){
        // Dedicated empty vertical volume over the middle corridor. Do not read unloaded chunks.
        for(int x=5;x<=7;x++)for(int z=5;z<=7;z++)for(int y=1;y<=3;y++){
            var p=s.at(x,y,z);
            if(!loaded(l,p)||!l.getBlockState(p).isAir()||!l.getFluidState(p).isEmpty())return false;
        }
        return true;
    }
    public static int fact(Site s,BlockPos p){return s.first().equals(p)?1:s.second().equals(p)?2:0;}
    public static boolean target(Site s,BlockPos p){return fact(s,p)!=0||s.detector().equals(p)
            ||ViewpointTrace.eyeSign(s).equals(p)||ViewpointTrace.targetSign(s).equals(p)||ViewpointTrace.ceiling(s).equals(p);}
    public static Site locate(ServerLevel l,BlockPos p){
        if(!l.dimension().equals(Level.OVERWORLD)||!loaded(l,p))return null;
        if(!(l.getBlockEntity(p) instanceof SignBlockEntity)&&!l.getBlockState(p).is(Blocks.DAYLIGHT_DETECTOR)
                &&!l.getBlockState(p).is(Blocks.DARK_OAK_PLANKS))return null;
        var type=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("weather_station"));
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
