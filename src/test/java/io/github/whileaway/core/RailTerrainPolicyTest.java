package io.github.whileaway.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RailTerrainPolicyTest {
    @Test
    void acceptsFlatTerrainAfterExactlyTwentyFivePairedSamples() {
        int[] calls = {0};
        var result = RailTerrainPolicy.assess(
                10, 20, 19, 17,
                (x, z) -> { calls[0]++; return 70; },
                (x, z) -> { calls[0]++; return 70; });

        assertEquals(RailTerrainPolicy.Outcome.ACCEPTED, result.outcome());
        assertTrue(result.accepted());
        assertEquals(25, result.samplesChecked());
        assertEquals(50, calls[0]);
    }

    @Test
    void classifiesMismatchedHeightmapsWithoutCallingThemWater() {
        var result = RailTerrainPolicy.assess(0, 0, 19, 17,
                (x, z) -> 70,
                (x, z) -> 69);

        assertEquals(RailTerrainPolicy.Outcome.HEIGHTMAP_MISMATCH, result.outcome());
        assertEquals(1, result.samplesChecked());
        assertFalse(result.accepted());
    }

    @Test
    void retainsTwoBlockReliefThreshold() {
        var accepted = RailTerrainPolicy.assess(0, 0, 19, 17,
                (x, z) -> 70 + x / 9,
                (x, z) -> 70 + x / 9);
        var rejected = RailTerrainPolicy.assess(0, 0, 19, 17,
                (x, z) -> 70 + x / 6,
                (x, z) -> 70 + x / 6);

        assertEquals(RailTerrainPolicy.Outcome.ACCEPTED, accepted.outcome());
        assertEquals(RailTerrainPolicy.Outcome.RELIEF_REJECTED, rejected.outcome());
        assertTrue(rejected.samplesChecked() >= 1);
        assertTrue(rejected.samplesChecked() <= 25);
    }

    @Test
    void rejectsOversizedFootprintsBeforeQueryingHeightmaps() {
        int[] calls = {0};
        var result = RailTerrainPolicy.assess(0, 0, 34, 17,
                (x, z) -> { calls[0]++; return 70; },
                (x, z) -> { calls[0]++; return 70; });

        assertEquals(RailTerrainPolicy.Outcome.FOOTPRINT_REJECTED, result.outcome());
        assertEquals(0, result.samplesChecked());
        assertEquals(0, calls[0]);
    }

    @Test
    void boundedSearchPreservesOriginalAndFindsDryOffset(){
        assertEquals(new RailTerrainPolicy.Offset(0,0),RailTerrainPolicy.search(0,0,9,9,(x,z)->70,(x,z)->70,(x,z)->true));
        var selected=RailTerrainPolicy.search(0,0,9,9,(x,z)->70,(x,z)->z<4?69:70,(x,z)->true);
        assertEquals(new RailTerrainPolicy.Offset(0,4),selected);
    }

    @Test
    void boundedSearchNeverBypassesSafetyOrCallerGate(){
        int[] calls={0};
        assertNull(RailTerrainPolicy.search(0,0,9,9,(x,z)->70,(x,z)->70,(x,z)->{calls[0]++;return false;}));
        assertEquals(25,calls[0]);
        assertNull(RailTerrainPolicy.search(0,0,9,9,(x,z)->70,(x,z)->69,(x,z)->true));
        assertNull(RailTerrainPolicy.search(0,0,33,9,(x,z)->70,(x,z)->70,(x,z)->true));
    }

    @Test
    void denseSearchFindsOffsetBetweenLegacyGridPointsAndNeverExpandsFootprintChunks(){
        var choice=RailTerrainPolicy.searchDense(0,0,9,9,(x,z)->70,
                (x,z)->z==1||z==3||z==5||z==7||z==9?70:69,
                (dx,dz)->dx==0&&RailTerrainPolicy.withinOriginalChunks(0,0,9,9,dx,dz));
        assertEquals(new RailTerrainPolicy.Offset(0,1),choice);
        assertFalse(RailTerrainPolicy.withinOriginalChunks(0,0,9,9,-1,0));
        assertFalse(RailTerrainPolicy.withinOriginalChunks(-16,-16,9,9,-1,0));
        assertTrue(RailTerrainPolicy.withinOriginalChunks(-16,-16,9,9,1,1));
        int[] calls={0};
        assertNull(RailTerrainPolicy.searchDense(0,0,9,9,(x,z)->70,(x,z)->70,
                (dx,dz)->{calls[0]++;return false;}));
        assertEquals(RailTerrainPolicy.MAX_DENSE_OFFSETS,calls[0]);
    }

    @Test
    void preservesSurfaceThenFloorQueryOrderAndShortCircuit() {
        StringBuilder order = new StringBuilder();
        var result = RailTerrainPolicy.assess(0, 0, 19, 17,
                (x, z) -> { order.append("S"); return 71; },
                (x, z) -> { order.append("F"); return 70; });

        assertEquals("SF", order.toString());
        assertEquals(RailTerrainPolicy.Outcome.HEIGHTMAP_MISMATCH, result.outcome());
        assertEquals(1, result.samplesChecked());
    }
}
