package io.github.whileaway.core;

/** Conservative noise-column gate for a single-chunk underground candidate. */
public final class ExcavationTerrain {
    public enum Cell { ROCK, AIR, OTHER }
    public enum Outcome { ACCEPTED, FOOTPRINT_REJECTED, SUBSTRATE_REJECTED, ENTRANCE_REJECTED }
    @FunctionalInterface public interface Sample { Cell at(int x,int y,int z); }
    private ExcavationTerrain(){}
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
        // At least one mouth must connect to a dry, two-block-high open approach.
        // Noise columns do not establish final carver or feature results.
        for(int end:new int[]{-1,1}){
            boolean open=true;
            for(int side=-1;side<=1;side++)for(int f=1;f<=2;f++){
                int px=width==9?x+4+side:x+(end<0?-f:width-1+f);
                int pz=depth==9?z+4+side:z+(end<0?-f:depth-1+f);
                if(sample.at(px,y,pz)!=Cell.ROCK||sample.at(px,y+1,pz)!=Cell.AIR
                        ||sample.at(px,y+2,pz)!=Cell.AIR)open=false;
            }
            if(open)return Outcome.ACCEPTED;
        }
        return Outcome.ENTRANCE_REJECTED;
    }
}
