package io.github.whileaway;

import io.github.whileaway.content.RailSurveyKit;
import io.github.whileaway.core.RailSurveyLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Test original template signs and portable, item-only observation state. */
@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class RailSurveyGameTests {
    @GameTest(template = "empty")
    public static void officeSignProvidesDirectObservation(GameTestHelper helper) {
        var origin = helper.absolutePos(new BlockPos(1, 1, 1));
        var template = helper.getLevel().getStructureManager()
                .get(WhileAway.id("rail_signal_office")).orElseThrow();
        helper.assertTrue(template.placeInWorld(helper.getLevel(), origin, origin,
                new StructurePlaceSettings(), helper.getLevel().getRandom(),
                Block.UPDATE_ALL), "office template placed");
        var observation = RailSurveyKit.readSign(helper.getLevel(), origin.offset(3, 1, 6));
        helper.assertTrue(observation == RailSurveyLogic.Observation.SIGNAL_OFFICE,
                "actual office sign is read without changing it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void passageDiscrepancyPersistsOnlyOnTheHeldNotebook(GameTestHelper helper) {
        var origin = helper.absolutePos(new BlockPos(1, 1, 1));
        var template = helper.getLevel().getStructureManager()
                .get(WhileAway.id("rail_maintenance_passage")).orElseThrow();
        helper.assertTrue(template.placeInWorld(helper.getLevel(), origin, origin,
                new StructurePlaceSettings(), helper.getLevel().getRandom(),
                Block.UPDATE_ALL), "passage template placed");
        var observation = RailSurveyKit.readSign(helper.getLevel(), origin.offset(10, 1, 12));
        helper.assertTrue(observation == RailSurveyLogic.Observation.MAINTENANCE_PASSAGE,
                "actual passage sign contains both 16 and 17");
        ItemStack notebook = new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        ItemStack other = new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        helper.assertTrue(RailSurveyKit.remember(notebook, observation), "first reading recorded");
        helper.assertTrue(!RailSurveyKit.remember(notebook, observation), "duplicate reading ignored");
        helper.assertTrue(RailSurveyKit.observations(other) == 0, "other notebook remains blank");
        helper.assertTrue(RailSurveyKit.observations(notebook.copy()) == RailSurveyLogic.PASSAGE_FLAG,
                "copied item retains its data component");
        helper.assertTrue(RailSurveyKit.remember(notebook, RailSurveyLogic.Observation.SIGNAL_OFFICE),
                "second independent sign can be recorded");
        helper.assertTrue(RailSurveyLogic.complete(RailSurveyKit.observations(notebook)),
                "comparison unlocked without story progression");
        helper.succeed();
    }
}
