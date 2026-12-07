package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Read an intact postal sorting office in loaded chunks only. */
public final class PostObservation {
    public record Site(BlockPos origin,int turns){
        public BlockPos at(int x,int y,int z){return HorizonGeometry.at(origin,turns,x,y,z);}
        public BlockPos first(){return at(1,2,5);}
        public BlockPos second(){return at(13,2,10);}
        public BlockPos leftBarrel(){return at(1,1,8);}
        public BlockPos rightBarrel(){return at(13,1,8);}
    }
    private PostObservation(){}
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
        if(!sign(l,s.at(3,2,1),"08","우편 분류소","POST","SORTING")
                ||!sign(l,s.first(),"B-08","ACCEPTED 03","19:25","접수 3")
                ||!sign(l,s.second(),"B-08","RECEIPTS 02","20:15","수령증 2"))return false;
        for(int x=6;x<=8;x++)for(int z=0;z<15;z++){
            var p=s.at(x,0,z);
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.POLISHED_ANDESITE)
                    ||!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir()||!l.getBlockState(p.above(3)).isAir())return false;
        }
        return true;
    }
    public static boolean echoReady(ServerLevel l,Site s){
        if(!intact(l,s))return false;
        var a=s.leftBarrel();var b=s.rightBarrel();
        return loaded(l,a)&&loaded(l,b)&&l.getBlockState(a).is(Blocks.BARREL)
                &&l.getBlockState(b).is(Blocks.BARREL)
                &&!l.getBlockState(a).getValue(net.minecraft.world.level.block.BarrelBlock.OPEN)
                &&!l.getBlockState(b).getValue(net.minecraft.world.level.block.BarrelBlock.OPEN);
    }
    /** Diagnostic only. Call from the disposable natural generation survey. */
    public static String diagnose(ServerLevel l,Site s){
        boolean title=sign(l,s.at(3,2,1),"08","우편 분류소","POST","SORTING");
        boolean first=sign(l,s.first(),"B-08","ACCEPTED 03","19:25","접수 3");
        boolean second=sign(l,s.second(),"B-08","RECEIPTS 02","20:15","수령증 2");
        int unloaded=0,floor=0,obstruction=0;
        String sample="none";
        for(int x=6;x<=8;x++)for(int z=0;z<15;z++){
            var p=s.at(x,0,z);
            if(!loaded(l,p)){unloaded++;continue;}
            if(!l.getBlockState(p).is(Blocks.POLISHED_ANDESITE)){
                floor++;
                if(sample.equals("none"))sample=p.toShortString()+":"+l.getBlockState(p);
            }
            for(int y=1;y<=3;y++)if(!l.getBlockState(p.above(y)).isAir()){
                obstruction++;
                if(sample.equals("none"))sample=p.above(y).toShortString()+":"+l.getBlockState(p.above(y));
            }
        }
        return "turn="+s.turns()+" origin="+s.origin().toShortString()+" title="+title+" first="+first
                +" second="+second+" unloaded="+unloaded+" floor="+floor+" obstruction="+obstruction+" sample="+sample;
    }
    public static Site inspect(ServerLevel l,BoundingBox box){
        if(box.getXSpan()!=15||box.getYSpan()!=10||box.getZSpan()!=15)return null;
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
    public static int fact(Site s,BlockPos p){return s.first().equals(p)?1:s.second().equals(p)?2:0;}
    public static boolean target(Site s,BlockPos p){return fact(s,p)!=0;}
    public static Site locate(ServerLevel l,BlockPos p){
        if(!l.dimension().equals(Level.OVERWORLD)||!loaded(l,p))return null;
        if(!(l.getBlockEntity(p) instanceof SignBlockEntity))return null;
        var type=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("post_sorting_office"));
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
