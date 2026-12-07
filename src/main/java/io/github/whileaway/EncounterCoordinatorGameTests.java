package io.github.whileaway;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.UUID;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class EncounterCoordinatorGameTests {
    @GameTest(template="empty")
    public static void optionalThreatContextPreservesCanonicalReadingAndChase(GameTestHelper h){
        var data=new NarrativeData();
        var id=UUID.randomUUID();
        h.assertTrue(data.optionalEncounterAllowed(id,100),"absent record allowed");
        var entry=data.entry(id);
        entry.readingUntil=200;
        h.assertTrue(!data.optionalEncounterAllowed(id,199),"reading protected");
        h.assertTrue(data.optionalEncounterAllowed(id,200),"reading boundary");
        var encounter=UUID.randomUUID();
        entry.encounter=encounter;
        h.assertTrue(!data.optionalEncounterAllowed(id,200),"canonical chase protected");
        h.assertTrue(entry.encounter.equals(encounter)&&entry.readingUntil==200,"existing entry unchanged");
        h.assertTrue(data.optionalEncounterAllowed(UUID.randomUUID(),200),"other player isolated");
        h.succeed();
    }
}
