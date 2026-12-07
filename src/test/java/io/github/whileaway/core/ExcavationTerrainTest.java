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
    @Test void preservesOriginalAndRepairsOutOfChunkFootprint(){
        var original=new Origin(0,-24,0);
        var accepted=select(original,9,6,11,0,0,this::normal,p->true);
        assertEquals(original,accepted.origin());
        assertEquals(1,accepted.attempts());
        var repaired=select(new Origin(8,-24,0),9,6,11,0,0,this::normal,p->true);
        assertNotNull(repaired.origin());
        assertEquals(Outcome.ACCEPTED,repaired.outcome());
        assertEquals(Outcome.ACCEPTED,assess(repaired.origin().x(),repaired.origin().y(),
                repaired.origin().z(),9,6,11,0,0,this::normal));
        assertEquals(repaired,select(new Origin(8,-24,0),9,6,11,0,0,this::normal,p->true));
    }
    @Test void searchesDepthAndRejectsUnsafeOrDisallowedCandidates(){
        Sample cave=(x,y,z)->z>=11&&y>=-35&&y<=-34?Cell.AIR:Cell.ROCK;
        var repaired=select(new Origin(0,-24,0),9,6,11,0,0,cave,p->true);
        assertNotNull(repaired.origin());
        assertEquals(-36,repaired.origin().y());
        var blocked=select(new Origin(0,-24,0),9,6,11,0,0,cave,p->false);
        assertNull(blocked.origin());
        assertEquals(Outcome.BIOME_REJECTED,blocked.outcome());
        assertTrue(blocked.attempts()<=MAX_ATTEMPTS);
        var unsafe=select(new Origin(0,-24,0),9,6,11,0,0,(x,y,z)->Cell.OTHER,p->true);
        assertNull(unsafe.origin());
        assertEquals(Outcome.SUBSTRATE_REJECTED,unsafe.outcome());
    }
    @Test void negativeChunkAndRotatedSearchRemainBounded(){
        Sample cave=(x,y,z)->x< -32&&y>=-23&&y<=-22?Cell.AIR:Cell.ROCK;
        var result=select(new Origin(-30,-24,-16),11,6,9,-2,-1,cave,p->true);
        assertNotNull(result.origin());
        var p=result.origin();
        assertEquals(Outcome.ACCEPTED,assess(p.x(),p.y(),p.z(),11,6,9,-2,-1,cave));
        assertTrue(result.attempts()<=MAX_ATTEMPTS);
        var closed=select(new Origin(-30,-24,-16),11,6,9,-2,-1,(x,y,z)->Cell.ROCK,p0->true);
        assertNull(closed.origin());
        assertEquals(Outcome.ENTRANCE_REJECTED,closed.outcome());
        assertTrue(closed.attempts()<=MAX_ATTEMPTS);
    }
    @Test void denseFallbackFindsNarrowDryMouthBetweenLegacyOriginsAndLevels(){
        Sample narrow=(x,y,z)->x>=4&&x<=6&&z>=13&&z<=14&&y>=-24&&y<=-23
                ?Cell.AIR:Cell.ROCK;
        var selected=select(new Origin(0,-24,0),9,6,11,0,0,narrow,p->true);
        assertEquals(new Origin(1,-25,2),selected.origin());
        assertTrue(selected.attempts()>LEGACY_MAX_ATTEMPTS);
        assertTrue(selected.attempts()<=MAX_ATTEMPTS);
        assertEquals(Outcome.ACCEPTED,assess(1,-25,2,9,6,11,0,0,narrow));
        var wet=select(new Origin(0,-24,0),9,6,11,0,0,
                (x,y,z)->x==5&&z==13&&y==-24?Cell.OTHER:narrow.at(x,y,z),p->true);
        assertNull(wet.origin());
        var denied=select(new Origin(0,-24,0),9,6,11,0,0,narrow,p->false);
        assertNull(denied.origin());
        assertEquals(Outcome.BIOME_REJECTED,denied.outcome());
    }
    @Test void denseFallbackCannotExceedSingleChunkSearchAndIsDeterministic(){
        Sample rock=(x,y,z)->Cell.ROCK;
        for(int[] span:new int[][]{{9,11},{11,9}}){
            var first=select(new Origin(-32,-24,-16),span[0],6,span[1],-2,-1,rock,p->true);
            assertEquals(1728,first.attempts());
            assertEquals(Outcome.ENTRANCE_REJECTED,first.outcome());
            assertEquals(first,select(new Origin(-32,-24,-16),span[0],6,span[1],-2,-1,rock,p->true));
        }
    }
    @Test void localBiomeRiskIncludesBothMouthsAndNegativeQuartBoundaries(){
        var p=new Origin(-16,-24,-16);
        var seen=new java.util.HashSet<String>();
        assertTrue(localBiomeSafe(p,9,11,(x,y,z)->{seen.add(x+","+y+","+z);return true;}));
        assertEquals(45,seen.size());
        assertTrue(seen.contains("-4,-7,-5"));
        assertTrue(seen.contains("-2,-5,-1"));
        assertFalse(localBiomeSafe(p,9,11,(x,y,z)->!(x==-4&&y==-6&&z==-5)));
        assertFalse(localBiomeSafe(p,11,9,(x,y,z)->!(x==-5&&y==-6&&z==-4)));
        assertFalse(localBiomeSafe(p,10,10,(x,y,z)->{fail("invalid footprint sampled");return true;}));
    }
    @Test void generationRequiresMoreSupportWithoutChangingFinalApproachContract(){
        Sample thin=(x,y,z)->z>=11&&y==-26?Cell.AIR:normal(x,y,z);
        assertTrue(mouthOpen(0,-24,0,9,11,thin));
        assertFalse(mouthSupported(0,-24,0,9,11,thin));
        assertEquals(Outcome.ENTRANCE_REJECTED,assess(0,-24,0,9,6,11,0,0,thin));
        assertTrue(mouthSupported(0,-24,0,9,11,this::normal));
        Sample rotated=(x,y,z)->x<0&&y>=-23&&y<=-22?Cell.AIR:
                x<0&&y==-25?Cell.OTHER:Cell.ROCK;
        assertTrue(mouthOpen(0,-24,0,11,9,rotated));
        assertFalse(mouthSupported(0,-24,0,11,9,rotated));
        Sample alternate=(x,y,z)->(z>=11||z<0)&&y>=-23&&y<=-22?Cell.AIR:
                z>=11&&y==-26?Cell.AIR:Cell.ROCK;
        assertTrue(mouthSupported(0,-24,0,9,11,alternate));
        assertEquals(Outcome.ACCEPTED,assess(0,-24,0,9,6,11,0,0,alternate));
    }
    @Test void cartSoundStartsOnceAtMovementOnset(){
        int starts=0;
        for(int t=-1;t<=ExcavationCartLogic.LIMIT;t++)if(ExcavationCartLogic.soundStarts(t))starts++;
        assertEquals(1,starts);
        assertTrue(ExcavationCartLogic.soundStarts(10));
        assertEquals(8,ExcavationCartLogic.along(10),1e-8);
        assertTrue(ExcavationCartLogic.along(11)<8);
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
