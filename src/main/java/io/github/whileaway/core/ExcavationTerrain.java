package io.github.whileaway.core;

/** Conservative noise-column gate for a single-chunk underground candidate. */
public final class ExcavationTerrain {
    public enum Cell { ROCK, AIR, OTHER }
    public enum Outcome { ACCEPTED, FOOTPRINT_REJECTED, SUBSTRATE_REJECTED, ENTRANCE_REJECTED, BIOME_REJECTED }
    @FunctionalInterface public interface Sample { Cell at(int x,int y,int z); }
    public record Origin(int x,int y,int z){}
    public record Selection(Origin origin,Outcome outcome,int attempts){}
    @FunctionalInterface public interface BiomeGate { boolean allows(Origin origin); }
    public static final int MAX_ATTEMPTS=91;
    private static final int[] LEVELS={-24,-20,-28,-16,-32,-13,-36,-40,-44,-48};
    private ExcavationTerrain(){}

    /** Preserve an accepted original. Search only bounded origins in the candidate chunk. */
    public static Selection select(Origin original,int width,int height,int depth,
            int chunkX,int chunkZ,Sample sample,BiomeGate biome){
        if(height!=6||!((width==9&&depth==11)||(width==11&&depth==9)))
            return new Selection(null,Outcome.FOOTPRINT_REJECTED,0);
        var candidates=new java.util.LinkedHashSet<Origin>();
        candidates.add(original);
        int x=chunkX*16,z=chunkZ*16;
        int maxX=16-width,maxZ=16-depth;
        int[] xs={maxX/2,0,maxX},zs={maxZ/2,0,maxZ};
        for(int y:LEVELS)for(int dx:xs)for(int dz:zs)
            candidates.add(new Origin(x+dx,y,z+dz));
        Outcome reason=Outcome.FOOTPRINT_REJECTED;
        int attempts=0;
        for(var p:candidates){
            attempts++;
            var result=assess(p.x(),p.y(),p.z(),width,height,depth,chunkX,chunkZ,sample);
            if(result==Outcome.ACCEPTED){
                if(biome.allows(p))return new Selection(p,result,attempts);
                result=Outcome.BIOME_REJECTED;
            }
            if(result.ordinal()>reason.ordinal())reason=result;
        }
        return new Selection(null,reason,attempts);
    }
    public static Outcome assess(int x,int y,int z,int width,int height,int depth,
            int chunkX,int chunkZ,Sample sample){
        if(height!=6||!((width==9&&depth==11)||(width==11&&depth==9))
                ||y< -48||y+height-1> -8
                ||(x>>4)!=chunkX||((x+width-1)>>4)!=chunkX
                ||(z>>4)!=chunkZ||((z+depth-1)>>4)!=chunkZ)
            return Outcome.FOOTPRINT_REJECTED;
        for(int a=0;a<width;a++)for(int d=0;d<depth;d++){
            if(sample.at(x+a,y-1,z+d)!=Cell.ROCK)return Outcome.SUBSTRATE_REJECTED;
            for(int up=0;up<height;up++){
                var cell=sample.at(x+a,y+up,z+d);
                if(cell!=Cell.AIR&&cell!=Cell.ROCK)return Outcome.SUBSTRATE_REJECTED;
            }
        }
        return mouthOpen(x,y,z,width,depth,sample)?Outcome.ACCEPTED:Outcome.ENTRANCE_REJECTED;
    }

    /** Check the same external approach in noise columns or final survey blocks. */
    public static boolean mouthOpen(int x,int y,int z,int width,int depth,Sample sample){
        if(!((width==9&&depth==11)||(width==11&&depth==9)))return false;
        for(int end:new int[]{-1,1}){
            boolean open=true;
            for(int side=-1;side<=1;side++)for(int f=1;f<=2;f++){
                int px=width==9?x+4+side:x+(end<0?-f:width-1+f);
                int pz=depth==9?z+4+side:z+(end<0?-f:depth-1+f);
                if(sample.at(px,y,pz)!=Cell.ROCK||sample.at(px,y+1,pz)!=Cell.AIR
                        ||sample.at(px,y+2,pz)!=Cell.AIR)open=false;
            }
            if(open)return true;
        }
        return false;
    }
}
