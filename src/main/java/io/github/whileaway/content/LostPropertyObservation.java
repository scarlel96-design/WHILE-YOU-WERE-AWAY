package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Read an intact lost property depot in loaded chunks only. */
public final class LostPropertyObservation {
    public record Site(BlockPos origin,int turns){
        public BlockPos at(int x,int y,int z){return HorizonGeometry.at(origin,turns,x,y,z);}
        public BlockPos first(){return at(1,2,4);}
        public BlockPos second(){return at(11,2,8);}
        public BlockPos third(){return at(1,2,10);}
        public BlockPos parcel(){return at(6,1,6);}
    }
    private LostPropertyObservation(){}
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
        if(!sign(l,s.at(3,2,1),"12","유실물 보관소","LOST","PROPERTY")
                ||!sign(l,s.first(),"L-12","INTAKE 04","17:35","접수 4")
                ||!sign(l,s.second(),"L-12","RELEASE 04","21:05","반환 4")
                ||!sign(l,s.third(),"L-12","HOLD 01","DATE UNKNOWN","보관 1"))return false;
        for(int x=5;x<=7;x++)for(int z=0;z<13;z++){
            var p=s.at(x,0,z);
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.POLISHED_ANDESITE)
                    ||!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir()||!l.getBlockState(p.above(3)).isAir())return false;
        }
        return true;
    }
    /** Diagnostic only, in the disposable natural-generation survey. */
    public static String diagnose(ServerLevel l,Site s){
        boolean title=sign(l,s.at(3,2,1),"12","유실물 보관소","LOST","PROPERTY");
        boolean first=sign(l,s.first(),"L-12","INTAKE 04","17:35","접수 4");
        boolean second=sign(l,s.second(),"L-12","RELEASE 04","21:05","반환 4");
        boolean third=sign(l,s.third(),"L-12","HOLD 01","DATE UNKNOWN","보관 1");
        int unloaded=0,floor=0,obstruction=0;String sample="none";
        for(int x=5;x<=7;x++)for(int z=0;z<13;z++){
            var p=s.at(x,0,z);
            if(!loaded(l,p)){unloaded++;continue;}
            if(!l.getBlockState(p).is(Blocks.POLISHED_ANDESITE)){
                floor++;if(sample.equals("none"))sample=p.toShortString()+":"+l.getBlockState(p);
            }
            for(int y=1;y<=3;y++)if(!l.getBlockState(p.above(y)).isAir()){
                obstruction++;if(sample.equals("none"))sample=p.above(y).toShortString()+":"+l.getBlockState(p.above(y));
            }
        }
        return "turn="+s.turns()+" origin="+s.origin().toShortString()+" title="+title+" first="+first+
                " second="+second+" third="+third+" unloaded="+unloaded+" floor="+floor+" obstruction="+obstruction+" sample="+sample;
    }
    public static Site inspect(ServerLevel l,BoundingBox box){
        if(box.getXSpan()!=13||box.getYSpan()!=8||box.getZSpan()!=13)return null;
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
    public static int fact(Site s,BlockPos p){return s.first().equals(p)?1:s.second().equals(p)?2:s.third().equals(p)?4:0;}
    public static boolean target(Site s,BlockPos p){return fact(s,p)!=0;}
    public static Site locate(ServerLevel l,BlockPos p){
        if(!l.dimension().equals(Level.OVERWORLD)||!loaded(l,p))return null;
        if(!(l.getBlockEntity(p) instanceof SignBlockEntity))return null;
        var type=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("lost_property_depot"));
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
