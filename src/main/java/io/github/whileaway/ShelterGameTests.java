package io.github.whileaway;

import io.github.whileaway.content.AnnexNotebook;
import io.github.whileaway.content.AnnexObservation;
import io.github.whileaway.content.RailSurveyKit;
import io.github.whileaway.content.ShelterNotebook;
import io.github.whileaway.content.ShelterObservation;
import io.github.whileaway.core.RailSurveyLogic;
import io.github.whileaway.core.ShelterRecordLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class ShelterGameTests {
    private static ShelterObservation.Site place(GameTestHelper h,boolean rotated){
        return place(h,rotated,false);
    }
    private static ShelterObservation.Site place(GameTestHelper h,boolean rotated,boolean revision){
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(rotated?13:1,1,1));
        var template=level.getStructureManager().get(WhileAway.id(revision?"return_shelter_v2":"return_shelter")).orElseThrow();
        var settings=new StructurePlaceSettings();
        if(rotated)settings.setRotation(Rotation.CLOCKWISE_90);
        h.assertTrue(template.placeInWorld(level,origin,origin,settings,level.getRandom(),Block.UPDATE_ALL),
                "shelter placed");
        int top=origin.getY()+(revision?7:5);
        var box=rotated?new BoundingBox(origin.getX()-10,origin.getY(),origin.getZ(),
                origin.getX(),top,origin.getZ()+8):
                new BoundingBox(origin.getX(),origin.getY(),origin.getZ(),
                origin.getX()+8,top,origin.getZ()+10);
        var site=ShelterObservation.inspect(level,box);
        h.assertTrue(site!=null&&site.origin().equals(origin)&&site.turns()==(rotated?1:0),
                "actual records and central passage recognized");
        return site;
    }

    @GameTest(template="empty")
    public static void revisedShelterRetainsRecordsAndRoof(GameTestHelper h){
        var s=place(h,true,true);
        var level=h.getLevel();
        h.assertTrue(level.getBlockState(s.at(4,7,5)).is(Blocks.DARK_OAK_PLANKS),"ridge");
        h.assertTrue(level.getBlockState(s.at(4,4,5)).is(Blocks.SEA_LANTERN),"beam light");
        h.assertTrue(level.getBlockState(s.at(0,1,0)).is(Blocks.MOSSY_STONE_BRICKS),"weathered footing");
        h.assertTrue(level.getBlockState(s.at(2,2,5)).is(Blocks.SPRUCE_SLAB),"table");
        h.assertTrue(ShelterObservation.fact(s,s.pending())==ShelterRecordLogic.PENDING,"record");
        for(int z=0;z<=10;z++)for(int x=3;x<=5;x++)for(int y=1;y<=3;y++)
            h.assertTrue(level.getBlockState(s.at(x,y,z)).isAir(),"route clear");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void returnShelterHasUsefulFurnitureAndOpenExits(GameTestHelper h){
        var s=place(h,false);
        var level=h.getLevel();
        h.assertTrue(level.getBlockState(s.at(1,1,2)).is(Blocks.CRAFTING_TABLE),"crafting table");
        h.assertTrue(level.getBlockState(s.at(7,1,2)).is(Blocks.FURNACE),"furnace");
        for(int x:new int[]{1,7}){
            var entity=level.getBlockEntity(s.at(x,1,4));
            h.assertTrue(entity instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity,
                    "barrel entity exists");
            h.assertTrue(((net.minecraft.world.level.block.entity.BarrelBlockEntity)entity).isEmpty(),
                    "no free scripted loot");
        }
        for(int z:new int[]{0,10})for(int x=3;x<=5;x++)for(int y=1;y<=3;y++)
            h.assertTrue(level.getBlockState(s.at(x,y,z)).isAir(),"exit open");
        h.assertTrue(level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET)
                .containsKey(WhileAway.id("return_shelter")),"structure set registered");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void rotatedShelterRecordsAreDistinctAndRespectPlayerChanges(GameTestHelper h){
        var s=place(h,true);
        h.assertTrue(ShelterObservation.fact(s,s.pending())==ShelterRecordLogic.PENDING,"pending fact");
        h.assertTrue(ShelterObservation.fact(s,s.unverified())==ShelterRecordLogic.UNVERIFIED,"unverified fact");
        h.assertTrue(ShelterObservation.fact(s,s.at(2,2,1))==0,"site label is not evidence");
        var changed=s.at(4,1,5);
        h.getLevel().setBlock(changed,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!ShelterObservation.intact(h.getLevel(),s),"changed route rejected");
        h.assertTrue(h.getLevel().getBlockState(changed).is(Blocks.BRICKS),"player block preserved");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void shelterAndAnnexRecordsCompareWithoutOverwritingRailFacts(GameTestHelper h){
        var s=place(h,false);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var other=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var annex=new AnnexObservation.Site(s.origin().offset(100,0,0),0);
        var different=new ShelterObservation.Site(s.origin().offset(200,0,0),0);
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        ShelterNotebook.store(book,s,3);
        h.assertTrue(!ShelterNotebook.compared(book),"annex facts required");
        AnnexNotebook.store(book,annex,1);
        h.assertTrue(!ShelterNotebook.compared(book),"second annex fact required");
        AnnexNotebook.store(book,annex,3);
        h.assertTrue(ShelterNotebook.compared(book),"both sites compared without lamp solution");
        h.assertTrue(ShelterNotebook.compared(book.copy()),"copy retains both records");
        h.assertTrue(!ShelterNotebook.compared(other),"other book unaffected");
        h.assertTrue(ShelterNotebook.flags(book,different)==0,"different shelter cannot reuse facts");
        h.assertTrue(RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"prior rail facts retained");
        ShelterNotebook.store(book,different,1);
        h.assertTrue(!ShelterNotebook.compared(book),"site replacement clears comparison");
        h.assertTrue(AnnexNotebook.flags(book,annex)==3,"annex facts retained");
        h.succeed();
    }
}
