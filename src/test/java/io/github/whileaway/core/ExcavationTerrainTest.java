package io.github.whileaway.core;

import static io.github.whileaway.core.ExcavationTerrain.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ExcavationTerrainTest {
    private Cell normal(int x,int y,int z){
        return z>=11&&y>=-23&&y<=-22?Cell.AIR:Cell.ROCK;
    }
    @Test void acceptsOneOpenMouthAndRejectsClosedOrUnsafeSubstrate(){
        assertEquals(Outcome.ACCEPTED,assess(0,-24,0,9,6,11,0,0,this::normal));
        assertEquals(Outcome.ENTRANCE_REJECTED,assess(0,-24,0,9,6,11,0,0,(x,y,z)->Cell.ROCK));
        assertEquals(Outcome.SUBSTRATE_REJECTED,assess(0,-24,0,9,6,11,0,0,
                (x,y,z)->x==4&&y==-22&&z==5?Cell.OTHER:normal(x,y,z)));
        assertEquals(Outcome.SUBSTRATE_REJECTED,assess(0,-24,0,9,6,11,0,0,
                (x,y,z)->y==-25?Cell.AIR:normal(x,y,z)));
    }
    @Test void footprintRejectsBeforeSamplingAndRotatedMouthWorks(){
        assertEquals(Outcome.FOOTPRINT_REJECTED,assess(8,-24,0,9,6,11,0,0,(x,y,z)->{fail("sampled");return Cell.ROCK;}));
        assertEquals(Outcome.FOOTPRINT_REJECTED,assess(0,-2,0,9,6,11,0,0,(x,y,z)->{fail("sampled");return Cell.ROCK;}));
        assertEquals(Outcome.ACCEPTED,assess(0,-24,0,11,6,9,0,0,
                (x,y,z)->x<0&&y>=-23&&y<=-22?Cell.AIR:Cell.ROCK));
    }
    @Test void cartMovementRemainsInsideVerifiedVolume(){
        double previous=8;
        for(int t=0;t<ExcavationCartLogic.LIMIT;t++){
            double z=ExcavationCartLogic.along(t);
            assertTrue(z<=previous&&z>=2&&z<=8);
            assertTrue(z-.72>=0&&z+.72<=10);
            previous=z;
        }
        assertEquals(2,previous,1e-8);
    }
}
