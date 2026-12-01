package io.github.whileaway;

import io.github.whileaway.content.AnnexNotebook;
import io.github.whileaway.content.AnnexObservation;
import io.github.whileaway.core.AnnexLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class AnnexGameTests {
    private static AnnexObservation.Site place(GameTestHelper h,boolean rotated){
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(rotated?18:1,1,1));
        var template=level.getStructureManager().get(WhileAway.id("observation_annex")).orElseThrow();
        var settings=new StructurePlaceSettings();
        if(rotated)settings.setRotation(Rotation.CLOCKWISE_90);
        h.assertTrue(template.placeInWorld(level,origin,origin,settings,level.getRandom(),Block.UPDATE_ALL),
                "annex placed");
        var box=rotated?new BoundingBox(origin.getX()-14,origin.getY(),origin.getZ(),
                origin.getX(),origin.getY()+5,origin.getZ()+12):
                new BoundingBox(origin.getX(),origin.getY(),origin.getZ(),
                origin.getX()+12,origin.getY()+5,origin.getZ()+14);
        var site=AnnexObservation.inspect(level,box);
        h.assertTrue(site!=null&&site.origin().equals(origin)&&site.turns()==(rotated?1:0),
                "original records, sealed booths and both exits recognized");
        return site;
    }

    @GameTest(template="empty")
    public static void annexRealLeverCanMatchBothLit(GameTestHelper h){
        var site=place(h,false);
        var l=h.getLevel();
        h.assertTrue(l.getBlockState(site.firstLamp()).getValue(BlockStateProperties.LIT),"first initially lit");
        h.assertTrue(!l.getBlockState(site.secondLamp()).getValue(BlockStateProperties.LIT),"second initially dark");
        h.assertTrue(AnnexObservation.compare(l,site,3)==3,"mismatch not solved");
        var lever=site.at(7,1,7);
        ((LeverBlock)Blocks.LEVER).pull(l.getBlockState(lever),l,lever,null);
        h.assertTrue(l.getBlockState(site.secondLamp()).getValue(BlockStateProperties.LIT),"second lever lights lamp");
        h.assertTrue(AnnexObservation.compare(l,site,1)==1,"missing record not solved");
        h.assertTrue(AnnexObservation.compare(l,site,3)==7,"both lit accepted");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void annexRotatedRealLeverCanMatchBothDark(GameTestHelper h){
        var site=place(h,true);
        var l=h.getLevel();
        var lever=site.at(5,1,7);
        ((LeverBlock)Blocks.LEVER).pull(l.getBlockState(lever),l,lever,null);
        h.assertTrue(!l.getBlockState(site.firstLamp()).getValue(BlockStateProperties.LIT),"first lever extinguishes lamp");
        h.assertTrue(AnnexObservation.compare(l,site,3)==7,"both dark accepted in rotated site");
        var window=site.at(8,2,7);
        l.setBlock(window,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(AnnexObservation.compare(l,site,3)==3,"modified booth cannot complete");
        h.assertTrue(l.getBlockState(window).is(Blocks.BRICKS),"player replacement preserved");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void annexRecordStaysOnNotebookAndAtOneSite(GameTestHelper h){
        var site=place(h,false);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var other=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var different=new AnnexObservation.Site(site.origin().offset(100,0,0),site.turns());
        h.assertTrue(AnnexObservation.signAt(site,site.occupied())==AnnexLogic.OCCUPIED,"actual occupied sign");
        h.assertTrue(AnnexObservation.signAt(site,site.empty())==AnnexLogic.EMPTY,"actual empty sign");
        AnnexNotebook.store(book,site,3);
        h.assertTrue(AnnexNotebook.flags(book.copy(),site)==3,"copy retains record");
        h.assertTrue(AnnexNotebook.flags(other,site)==0,"other notebook unaffected");
        h.assertTrue(AnnexNotebook.flags(book,different)==0,"other site cannot borrow facts");
        AnnexNotebook.store(book,different,1);
        h.assertTrue(AnnexNotebook.flags(book,site)==0,"one active annex record");
        h.assertTrue(h.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE_SET)
                .containsKey(WhileAway.id("observation_annex")),"structure set registered");
        h.succeed();
    }
}
