package io.github.whileaway;

import io.github.whileaway.content.*;
import io.github.whileaway.core.RailSurveyLogic;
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
public final class ExcavationGameTests {
    private static ExcavationObservation.Site place(GameTestHelper h,boolean rotated){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(rotated?13:1,1,1));
        var template=level.getStructureManager().get(WhileAway.id("abandoned_excavation")).orElseThrow();
        var settings=new StructurePlaceSettings();
        if(rotated)settings.setRotation(Rotation.CLOCKWISE_90);
        h.assertTrue(template.placeInWorld(level,origin,origin,settings,level.getRandom(),Block.UPDATE_ALL),"template placed");
        var box=rotated?new BoundingBox(origin.getX()-10,origin.getY(),origin.getZ(),origin.getX(),origin.getY()+5,origin.getZ()+8)
                :new BoundingBox(origin.getX(),origin.getY(),origin.getZ(),origin.getX()+8,origin.getY()+5,origin.getZ()+10);
        var s=ExcavationObservation.inspect(level,box);
        h.assertTrue(s!=null&&s.turns()==(rotated?1:0)&&s.origin().equals(origin),"original records recognized");
        return s;
    }
    @GameTest(template="empty")
    public static void revisedExcavationKeepsRotatedCartSpaceAndRecords(GameTestHelper h){
        var l=h.getLevel();var origin=h.absolutePos(new BlockPos(13,1,1));
        var template=l.getStructureManager().get(WhileAway.id("abandoned_excavation_v2")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,origin,origin,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"revised excavation placed");
        var box=new BoundingBox(origin.getX()-10,origin.getY(),origin.getZ(),origin.getX(),origin.getY()+5,origin.getZ()+8);
        var site=ExcavationObservation.inspect(l,box);
        h.assertTrue(site!=null&&site.turns()==1,"original records and cart space");
        h.assertTrue(l.getBlockState(site.at(1,2,4)).is(Blocks.WEATHERED_COPPER),"equipment detail");
        h.assertTrue(l.getBlockState(site.at(4,4,5)).is(Blocks.POLISHED_DEEPSLATE),"dark crossbeam");
        var floor=site.at(4,0,5);l.setBlock(floor,Blocks.WATER.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!ExcavationObservation.intact(l,site,l::hasChunkAt),"flooded floor rejects effect");
        h.assertTrue(l.getBlockState(floor).is(Blocks.WATER),"no repair");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void excavationTemplateHasUsefulFurnitureAndOpenMouths(GameTestHelper h){
        var s=place(h,false);var l=h.getLevel();
        h.assertTrue(l.getBlockState(s.at(2,1,4)).is(Blocks.CRAFTING_TABLE),"crafting table");
        h.assertTrue(l.getBlockState(s.at(6,1,4)).is(Blocks.FURNACE),"furnace");
        for(int x:new int[]{2,6}){
            var barrel=l.getBlockEntity(s.at(x,1,7));
            h.assertTrue(barrel instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity,"barrel");
            h.assertTrue(((net.minecraft.world.level.block.entity.BarrelBlockEntity)barrel).isEmpty(),"no scripted loot");
        }
        h.assertTrue(l.registryAccess().registryOrThrow(Registries.STRUCTURE_SET)
                .containsKey(WhileAway.id("abandoned_excavation")),"registered set");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void excavationRotationAndPlayerBlockProtection(GameTestHelper h){
        var s=place(h,true);var l=h.getLevel();
        h.assertTrue(ExcavationObservation.inside(s,s.at(4,1,6)),"inside");
        h.assertTrue(!ExcavationObservation.inside(s,s.at(4,1,0)),"mouth not inside");
        h.assertTrue(ExcavationObservation.fact(s,s.stopped())==1&&ExcavationObservation.fact(s,s.absent())==2,"different records");
        var changed=s.at(4,1,5);l.setBlock(changed,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!ExcavationObservation.intact(l,s,l::hasChunkAt),"altered cart volume rejected");
        h.assertTrue(l.getBlockState(changed).is(Blocks.BRICKS),"preserved");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void excavationRecordAndDeferredOfferStayOnOneNotebook(GameTestHelper h){
        var s=place(h,false);
        var otherSite=new ExcavationObservation.Site(s.origin().offset(100,0,0),0);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());var other=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        ExcavationNotebook.store(book,s,1);
        h.assertTrue(!ExcavationNotebook.markOffered(book,s),"incomplete");
        ExcavationNotebook.store(book,s,3);
        h.assertTrue(!ExcavationNotebook.offered(book,s),"solved but deferred");
        h.assertTrue(ExcavationNotebook.markOffered(book,s)&&!ExcavationNotebook.markOffered(book,s),"one offer");
        ExcavationNotebook.store(book,s,3);
        h.assertTrue(ExcavationNotebook.offered(book.copy(),s),"copy and update preserve offer");
        h.assertTrue(!ExcavationNotebook.offered(other,s),"independent book");
        ExcavationNotebook.store(book,otherSite,1);
        h.assertTrue(ExcavationNotebook.flags(book,s)==0&&!ExcavationNotebook.offered(book,otherSite),"site isolation");
        h.assertTrue(RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"old evidence retained");
        h.succeed();
    }
}
