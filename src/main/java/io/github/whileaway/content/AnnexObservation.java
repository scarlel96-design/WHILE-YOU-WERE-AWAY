package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import io.github.whileaway.core.AnnexLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Recognize actual, intact windows and paired equipment in loaded chunks only. */
public final class AnnexObservation {
    public record Site(BlockPos origin,int turns){
        public BlockPos at(int x,int y,int z){
            return switch(turns){
                case 0 -> origin.offset(x,y,z);
                case 1 -> origin.offset(-z,y,x);
                case 2 -> origin.offset(-x,y,-z);
                case 3 -> origin.offset(z,y,-x);
                default -> throw new IllegalStateException("Invalid rotation");
            };
        }
        public BlockPos local(BlockPos p){
            int dx=p.getX()-origin.getX(),dy=p.getY()-origin.getY(),dz=p.getZ()-origin.getZ();
            return switch(turns){
                case 0 -> new BlockPos(dx,dy,dz);
                case 1 -> new BlockPos(dz,dy,-dx);
                case 2 -> new BlockPos(-dx,dy,-dz);
                case 3 -> new BlockPos(-dz,dy,dx);
                default -> throw new IllegalStateException("Invalid rotation");
            };
        }
        public boolean inCorridor(BlockPos p){
            var a=local(p);
            return a.getX()>=5&&a.getX()<=7&&a.getZ()>=4&&a.getZ()<=10
                    &&a.getY()>=1&&a.getY()<=3;
        }
        public BlockPos figureBase(int booth){return at(booth==0?2:10,1,8);}
        public boolean window(BlockPos p,int booth){
            var a=local(p);
            return a.getX()==(booth==0?4:8)&&a.getZ()>=5&&a.getZ()<=9
                    &&a.getY()>=2&&a.getY()<=3;
        }
        public BlockPos occupied(){return at(5,2,4);}
        public BlockPos empty(){return at(7,2,10);}
        public BlockPos firstLamp(){return at(4,1,7);}
        public BlockPos secondLamp(){return at(8,1,7);}
    }
    private AnnexObservation(){}
    private static boolean loaded(ServerLevel l,BlockPos p){
        return l.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;
    }
    private static boolean sign(ServerLevel l,BlockPos p,String status){
        return loaded(l,p) && l.getBlockEntity(p) instanceof SignBlockEntity s
                && s.getFrontText().getMessage(0,false).getString().equals("03")
                && s.getFrontText().getMessage(1,false).getString().equals("06:10")
                && s.getFrontText().getMessage(2,false).getString().equals(status);
    }
    public static boolean intact(ServerLevel l,Site s){
        if(!sign(l,s.occupied(),"OCCUPIED")||!sign(l,s.empty(),"EMPTY"))return false;
        for(var p:new BlockPos[]{s.firstLamp(),s.secondLamp()}){
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.COPPER_BULB))return false;
        }
        for(var p:new BlockPos[]{s.at(5,1,7),s.at(7,1,7)}){
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.LEVER))return false;
        }
        for(int x:new int[]{4,8}) for(int z=5;z<=9;z++) for(int y=2;y<=3;y++){
            var p=s.at(x,y,z);
            if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.GLASS))return false;
        }
        // The booth sound must not claim a sealed room after a player has opened one.
        for(int side:new int[]{0,1}){
            int min=side==0?1:9,max=side==0?3:11,outer=side==0?0:12,inner=side==0?4:8;
            for(int z=3;z<=11;z++)for(int y=1;y<=4;y++){
                var p=s.at(outer,y,z);
                if(!loaded(l,p)||!l.getBlockState(p).is(y==1?Blocks.POLISHED_ANDESITE:Blocks.WHITE_CONCRETE))return false;
            }
            for(int z:new int[]{3,11})for(int a=min;a<=max;a++)for(int y=1;y<=4;y++){
                var p=s.at(a,y,z);
                if(!loaded(l,p)||!l.getBlockState(p).is(Blocks.WHITE_CONCRETE))return false;
            }
            for(int a=min;a<=max;a++)for(int z=4;z<=10;z++)for(int y:new int[]{0,5}){
                var p=s.at(a,y,z);
                if(!loaded(l,p))return false;
                var expected=y==5?Blocks.SMOOTH_STONE:((a+z)%2==1?Blocks.SMOOTH_STONE:Blocks.LIGHT_GRAY_CONCRETE);
                if(!l.getBlockState(p).is(expected))return false;
            }
            for(int z=3;z<=11;z++)for(int y=1;y<=4;y++){
                var p=s.at(inner,y,z);
                var expected=y==1&&z==7?Blocks.COPPER_BULB:
                        y>=2&&y<=3&&z>=5&&z<=9?Blocks.GLASS:Blocks.WHITE_CONCRETE;
                if(!loaded(l,p)||!l.getBlockState(p).is(expected))return false;
            }
        }
        for(int z=0;z<=14;z++){
            var floor=s.at(6,0,z);
            if(!loaded(l,floor)||!l.getBlockState(floor).is(Blocks.POLISHED_ANDESITE)
                    ||!l.getBlockState(floor.above()).isAir()
                    ||!l.getBlockState(floor.above(2)).isAir())return false;
        }
        return true;
    }
    public static boolean paradoxSpaceClear(ServerLevel l,Site s){
        for(int booth=0;booth<2;booth++){
            var base=s.figureBase(booth);
            for(int y=0;y<3;y++){
                var p=base.above(y);
                if(!loaded(l,p)||!l.getBlockState(p).isAir())return false;
            }
            if(!loaded(l,base.below())||!l.getBlockState(base.below()).isCollisionShapeFullBlock(l,base.below()))return false;
        }
        return true;
    }
    public static Site inspect(ServerLevel l,BoundingBox box){
        // Recognize the original and the raised technical-roof revision.
        if(box.getYSpan()!=6&&box.getYSpan()!=9)return null;
        Site found=null;
        for(int t=0;t<4;t++){
            if(box.getXSpan()!=(t%2==0?13:15)||box.getZSpan()!=(t%2==0?15:13))continue;
            var s=new Site(new BlockPos(t==1||t==2?box.maxX():box.minX(),box.minY(),
                    t==2||t==3?box.maxZ():box.minZ()),t);
            if(!intact(l,s))continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
    public static Site locate(ServerLevel l,BlockPos clicked){
        if(!l.dimension().equals(Level.OVERWORLD))return null;
        var structure=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(WhileAway.id("observation_annex"));
        if(structure==null)return null;
        Site found=null;
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
            var chunk=l.getChunkSource().getChunkNow((clicked.getX()>>4)+x,(clicked.getZ()>>4)+z);
            if(chunk==null)continue;
            var start=chunk.getStartForStructure(structure);
            if(start==null||!start.isValid()||start.getPieces().size()!=1)continue;
            var box=start.getPieces().getFirst().getBoundingBox();
            if(!box.isInside(clicked))continue;
            var s=inspect(l,box);
            if(s==null||(!clicked.equals(s.occupied())&&!clicked.equals(s.empty())
                    &&!clicked.equals(s.firstLamp())&&!clicked.equals(s.secondLamp())))continue;
            if(found!=null)return null;
            found=s;
        }
        return found;
    }
    public static int signAt(Site s,BlockPos clicked){
        return clicked.equals(s.occupied())?AnnexLogic.OCCUPIED:
                clicked.equals(s.empty())?AnnexLogic.EMPTY:0;
    }
    public static int compare(ServerLevel l,Site s,int flags){
        if(!intact(l,s))return flags&AnnexLogic.MASK;
        return AnnexLogic.compare(flags,l.getBlockState(s.firstLamp()).getValue(BlockStateProperties.LIT),
                l.getBlockState(s.secondLamp()).getValue(BlockStateProperties.LIT));
    }
}
