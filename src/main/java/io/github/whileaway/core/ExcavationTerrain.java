package io.github.whileaway.core;

/** Conservative noise-column gate for a single-chunk underground candidate. */
public final class ExcavationTerrain {
    public enum Cell { ROCK, AIR, OTHER }
    public enum Outcome { ACCEPTED, FOOTPRINT_REJECTED, SUBSTRATE_REJECTED, ENTRANCE_REJECTED, BIOME_REJECTED }
    @FunctionalInterface public interface Sample { Cell at(int x,int y,int z); }
    public record Origin(int x,int y,int z){}
    public record Selection(Origin origin,Outcome outcome,int attempts){}
    @FunctionalInterface public interface BiomeGate { boolean allows(Origin origin); }
    public static final int LEGACY_MAX_ATTEMPTS=91;
    // 8 * 6 horizontal origins, 36 vertical levels, plus the original candidate.
    public static final int MAX_ATTEMPTS=1729;
    private static final int[] LEVELS={-24,-20,-28,-16,-32,-13,-36,-40,-44,-48};
    private ExcavationTerrain(){}

    @FunctionalInterface public interface QuartRisk { boolean safe(int qx,int qy,int qz); }

    /** Check every biome quart intersecting the room and both two-block approaches.
     * This conservative filter cannot predict later decorations or geodes.
     */
    public static boolean localBiomeSafe(Origin p,int width,int depth,QuartRisk risk){
        if(!((width==9&&depth==11)||(width==11&&depth==9)))return false;
        int padX=width==11?2:0,padZ=depth==11?2:0;
        for(int qx=(p.x()-padX)>>2;qx<=(p.x()+width-1+padX)>>2;qx++)
            for(int qz=(p.z()-padZ)>>2;qz<=(p.z()+depth-1+padZ)>>2;qz++)
                for(int qy=(p.y()-1)>>2;qy<=(p.y()+5)>>2;qy++)
                    if(!risk.safe(qx,qy,qz))return false;
        return true;
    }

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
        // Preserve all legacy selections. Search remaining single-chunk origins only.
        // Reject closed mouths before the expensive full-volume check.
        for(int y=-24;y>=-48;y--){
            var found=searchLevel(y,width,height,depth,chunkX,chunkZ,sample,biome,candidates,attempts,reason);
            if(found.origin()!=null)return found;
            attempts=found.attempts();reason=found.outcome();
        }
        for(int y=-23;y<=-13;y++){
            var found=searchLevel(y,width,height,depth,chunkX,chunkZ,sample,biome,candidates,attempts,reason);
            if(found.origin()!=null)return found;
            attempts=found.attempts();reason=found.outcome();
        }
        return new Selection(null,reason,attempts);
    }

    private static Selection searchLevel(int y,int width,int height,int depth,
            int chunkX,int chunkZ,Sample sample,BiomeGate biome,java.util.Set<Origin> checked,
            int attempts,Outcome reason){
        int x=chunkX*16,z=chunkZ*16;
        for(int dx=0;dx<=16-width;dx++)for(int dz=0;dz<=16-depth;dz++){
            var p=new Origin(x+dx,y,z+dz);
            if(!checked.add(p))continue;
            attempts++;
            if(!mouthSupported(p.x(),p.y(),p.z(),width,depth,sample))continue;
            var outcome=assess(p.x(),p.y(),p.z(),width,height,depth,chunkX,chunkZ,sample);
            if(outcome==Outcome.ACCEPTED){
                if(biome.allows(p))return new Selection(p,outcome,attempts);
                outcome=Outcome.BIOME_REJECTED;
            }
            if(outcome.ordinal()>reason.ordinal())reason=outcome;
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
        return mouthSupported(x,y,z,width,depth,sample)?Outcome.ACCEPTED:Outcome.ENTRANCE_REJECTED;
    }

    /** Preserve the actual final-world survey contract: one rock floor layer. */
    public static boolean mouthOpen(int x,int y,int z,int width,int depth,Sample sample){
        return mouthFits(x,y,z,width,depth,sample,1);
    }

    /** Generation-only risk guard: require three predicted rock layers under one mouth.
     * Noise columns cannot establish final carver or decoration outcomes.
     */
    public static boolean mouthSupported(int x,int y,int z,int width,int depth,Sample sample){
        return mouthFits(x,y,z,width,depth,sample,3);
    }

    private static boolean mouthFits(int x,int y,int z,int width,int depth,Sample sample,int rockLayers){
        if(!((width==9&&depth==11)||(width==11&&depth==9)))return false;
        for(int end:new int[]{-1,1}){
            boolean open=true;
            for(int side=-1;side<=1;side++)for(int f=1;f<=2;f++){
                int px=width==9?x+4+side:x+(end<0?-f:width-1+f);
                int pz=depth==9?z+4+side:z+(end<0?-f:depth-1+f);
                if(open&&(sample.at(px,y+1,pz)!=Cell.AIR||sample.at(px,y+2,pz)!=Cell.AIR))open=false;
                for(int below=0;open&&below<rockLayers;below++)
                    if(sample.at(px,y-below,pz)!=Cell.ROCK)open=false;
            }
            if(open)return true;
        }
        return false;
    }
}
