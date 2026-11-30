package io.github.whileaway;

import io.github.whileaway.content.RailSurveyKit;
import io.github.whileaway.content.RailLampObservation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Rotation;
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

    @GameTest(template = "empty")
    public static void rotatedOfficeLampSupportsTwoActualReadings(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(20, 1, 2));
        var template = level.getStructureManager().get(WhileAway.id("rail_signal_office")).orElseThrow();
        h.assertTrue(template.placeInWorld(level, origin, origin,
                new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),
                level.getRandom(), Block.UPDATE_ALL), "office placed");
        var lamp = origin.offset(-6, 1, 7);
        var lever = origin.offset(-6, 1, 6);
        var initial = RailLampObservation.inspect(level, lamp);
        h.assertTrue(initial != null && initial.site() == RailSurveyLogic.Observation.SIGNAL_OFFICE,
                "rotated original equipment identified");
        ItemStack notebook = new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        h.assertTrue(!RailSurveyKit.rememberLamp(notebook, initial), "sign is required first");
        RailSurveyKit.remember(notebook, RailSurveyLogic.Observation.SIGNAL_OFFICE);
        var blockBefore = level.getBlockState(lamp);
        h.assertTrue(RailSurveyKit.rememberLamp(notebook, initial), "first reading");
        h.assertTrue(!RailSurveyKit.rememberLamp(notebook, initial), "duplicate ignored");
        h.assertTrue(level.getBlockState(lamp).equals(blockBefore), "reading does not edit lamp");
        ((LeverBlock)Blocks.LEVER).pull(level.getBlockState(lever), level, lever, null);
        var next = RailLampObservation.inspect(level, lamp);
        h.assertTrue(next != null && next.lit() != initial.lit(), "actual lever changes lamp");
        h.assertTrue(RailSurveyKit.rememberLamp(notebook, next), "contrasting reading");
        h.assertTrue(RailSurveyLogic.lampStatus(RailSurveyKit.lampObservations(notebook.copy()),
                RailSurveyLogic.Observation.SIGNAL_OFFICE).equals("both"), "copied notebook preserves both");
        h.assertTrue(!RailSurveyLogic.lampsCompared(RailSurveyKit.lampObservations(notebook)),
                "office alone does not complete comparison");
        h.assertTrue(RailSurveyKit.observations(notebook) == RailSurveyLogic.OFFICE_FLAG,
                "original sign data unchanged");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void passageLampRequiresIntactLocalEquipment(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(1, 1, 1));
        var template = level.getStructureManager().get(WhileAway.id("rail_maintenance_passage")).orElseThrow();
        h.assertTrue(template.placeInWorld(level, origin, origin, new StructurePlaceSettings(),
                level.getRandom(), Block.UPDATE_ALL), "passage placed");
        var lamp = origin.offset(10, 1, 8);
        var lever = origin.offset(10, 1, 7);
        var first = RailLampObservation.inspect(level, lamp);
        h.assertTrue(first != null && first.site() == RailSurveyLogic.Observation.MAINTENANCE_PASSAGE,
                "actual passage equipment identified");
        ItemStack notebook = new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(notebook, RailSurveyLogic.Observation.MAINTENANCE_PASSAGE);
        h.assertTrue(RailSurveyKit.rememberLamp(notebook, first), "first reading");
        ((LeverBlock)Blocks.LEVER).pull(level.getBlockState(lever), level, lever, null);
        var next = RailLampObservation.inspect(level, lamp);
        h.assertTrue(next != null && next.lit() != first.lit(), "second actual reading");
        int before = RailSurveyKit.lampObservations(notebook);
        var lampState = level.getBlockState(lamp);
        h.assertTrue(RailSurveyKit.rememberLamp(notebook, next), "contrasting passage state");
        int after = RailSurveyKit.lampObservations(notebook);
        h.assertTrue(RailSurveyLogic.passageEcho(before, after, next.site()),
                "actual contrasting passage reading qualifies for private echo");
        h.assertTrue(!RailSurveyLogic.passageEcho(after, after, next.site()),
                "repeat cannot trigger another echo");
        h.assertTrue(level.getBlockState(lamp).equals(lampState),
                "observation and echo decision do not edit equipment");
        h.assertTrue(RailSurveyKit.lampObservations(notebook) == 12, "only passage bits set");
        level.setBlock(lever, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        h.assertTrue(RailLampObservation.inspect(level, lamp) == null, "damaged equipment rejected");
        h.assertTrue(RailSurveyKit.lampObservations(notebook) == 12, "prior observations preserved");
        h.assertTrue(RailSurveyKit.lampObservations(new ItemStack(WhileAway.RAIL_SURVEY_KIT.get())) == 0,
                "another notebook is blank");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void passageApproachRecognizesOriginalAndRotatedGeometry(GameTestHelper h) {
        var level = h.getLevel();
        var template = level.getStructureManager()
                .get(WhileAway.id("rail_maintenance_passage")).orElseThrow();
        var origin = h.absolutePos(new BlockPos(1, 1, 1));
        h.assertTrue(template.placeInWorld(level, origin, origin, new StructurePlaceSettings(),
                level.getRandom(), Block.UPDATE_ALL), "original passage placed");
        var box = new net.minecraft.world.level.levelgen.structure.BoundingBox(
                origin.getX(), origin.getY(), origin.getZ(),
                origin.getX()+16, origin.getY()+8, origin.getZ()+20);
        var site = PassageApproachEvents.inspect(level, box);
        h.assertTrue(site != null && site.entrance().equals(origin.offset(8,4,1))
                && site.sign().equals(origin.offset(10,1,12)), "original geometry");
        var stair = site.entrance().below();
        level.setBlock(stair, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        h.assertTrue(PassageApproachEvents.inspect(level, box) == null, "missing stair cancels");
        // Reuse the fixture space to test the rotated template, without adding a second world.
        var rotatedOrigin = origin.offset(20,0,0);
        h.assertTrue(template.placeInWorld(level, rotatedOrigin, rotatedOrigin,
                new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),
                level.getRandom(), Block.UPDATE_ALL), "rotated passage placed");
        var rotatedBox = new net.minecraft.world.level.levelgen.structure.BoundingBox(
                rotatedOrigin.getX()-20, rotatedOrigin.getY(), rotatedOrigin.getZ(),
                rotatedOrigin.getX(), rotatedOrigin.getY()+8, rotatedOrigin.getZ()+16);
        var rotatedSite = PassageApproachEvents.inspect(level, rotatedBox);
        h.assertTrue(rotatedSite != null
                && rotatedSite.entrance().equals(rotatedOrigin.offset(-1,4,8))
                && rotatedSite.sign().equals(rotatedOrigin.offset(-12,1,10)),
                "rotated geometry");
        h.succeed();
    }
}
