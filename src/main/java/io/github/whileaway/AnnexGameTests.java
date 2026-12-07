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
        return place(h,rotated,false);
    }
    private static AnnexObservation.Site place(GameTestHelper h,boolean rotated,boolean revision){
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(rotated?18:1,1,1));
        var template=level.getStructureManager().get(WhileAway.id(revision?"observation_annex_v2":"observation_annex")).orElseThrow();
        var settings=new StructurePlaceSettings();
        if(rotated)settings.setRotation(Rotation.CLOCKWISE_90);
        h.assertTrue(template.placeInWorld(level,origin,origin,settings,level.getRandom(),Block.UPDATE_ALL),
                "annex placed");
        int top=origin.getY()+(revision?8:5);
        var box=rotated?new BoundingBox(origin.getX()-14,origin.getY(),origin.getZ(),
                origin.getX(),top,origin.getZ()+12):
                new BoundingBox(origin.getX(),origin.getY(),origin.getZ(),
                origin.getX()+12,top,origin.getZ()+14);
        var site=AnnexObservation.inspect(level,box);
        h.assertTrue(site!=null&&site.origin().equals(origin)&&site.turns()==(rotated?1:0),
                "original records, sealed booths and both exits recognized");
        return site;
    }

    @GameTest(template="empty")
    public static void shadowComparisonAnnexRecheckUsesLiveBooth(GameTestHelper h){
        var s=place(h,true,true);var l=h.getLevel();
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var w=new io.github.whileaway.content.WeatherObservation.Site(s.origin().offset(128,0,0),2);
        AnnexNotebook.store(book,s,7);
        io.github.whileaway.content.ShadowTraceNotebook.record(book,s);
        h.assertTrue(io.github.whileaway.content.ShadowComparison.pair(book)==null,"second source required");
        // Synthetic remote source for this isolated annex fixture.
        io.github.whileaway.content.WeatherNotebook.record(book,w,1);
        io.github.whileaway.content.WeatherNotebook.record(book,w,2);
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound("whileawayWeatherStation");t.putInt("Viewpoint",7);tag.put("whileawayWeatherStation",t);
        });
        h.assertTrue(io.github.whileaway.content.ShadowComparison.pair(book)!=null,"both independent sources");
        h.assertTrue(!io.github.whileaway.content.ShadowComparison.recheckAnnex(l,book,s),"mismatched lamps rejected");
        var lever=s.at(7,1,7);
        ((LeverBlock)Blocks.LEVER).pull(l.getBlockState(lever),l,lever,null);
        var p=s.at(10,1,8);
        var pig=net.minecraft.world.entity.EntityType.PIG.create(l);
        h.assertTrue(pig!=null,"occupancy fixture created");
        pig.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);
        h.assertTrue(l.addFreshEntity(pig),"occupancy fixture placed");
        h.assertTrue(!io.github.whileaway.content.ShadowComparison.recheckAnnex(l,book,s),"occupied booth refused");
        pig.discard();
        var wall=s.at(12,3,8);l.setBlock(wall,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!io.github.whileaway.content.ShadowComparison.recheckAnnex(l,book,s)&&l.getBlockState(wall).is(Blocks.BRICKS),"altered wall retained");
        l.setBlock(wall,Blocks.WHITE_CONCRETE.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(io.github.whileaway.content.ShadowComparison.recheckAnnex(l,book,s)
                &&io.github.whileaway.content.ShadowComparison.checks(book.copy())==1,"live annex recheck");
        h.assertTrue(!io.github.whileaway.content.ShadowComparison.recheckAnnex(l,book,s),"idempotent");
        AnnexNotebook.store(book,s,7);
        h.assertTrue(io.github.whileaway.content.ShadowComparison.checks(book)==1,"same source preserves recheck");
        AnnexNotebook.store(book,new AnnexObservation.Site(s.origin().offset(256,0,0),0),7);
        AnnexNotebook.store(book,s,7);io.github.whileaway.content.ShadowTraceNotebook.record(book,s);
        h.assertTrue(io.github.whileaway.content.ShadowComparison.checks(book)==0,"source replacement cannot revive recheck");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void fixedWallTraceUsesSealedLitBoothAndTypedSource(GameTestHelper h){
        var s=place(h,true,true);var l=h.getLevel();
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var other=new AnnexObservation.Site(s.origin().offset(100,0,0),0);
        h.assertTrue(!io.github.whileaway.content.ShadowTraceSpace.clear(l,s,p->true),"mismatched lamps refused");
        var lever=s.at(7,1,7);
        ((LeverBlock)Blocks.LEVER).pull(l.getBlockState(lever),l,lever,null);
        h.assertTrue(io.github.whileaway.content.ShadowTraceSpace.clear(l,s,p->true),"actual lit rotated empty booth");
        var base=io.github.whileaway.content.ShadowTraceSpace.base(s);
        h.assertTrue(!io.github.whileaway.content.ShadowTraceSpace.clear(l,s,p->!p.equals(base)),"unloaded rejected");
        l.setBlock(base,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!io.github.whileaway.content.ShadowTraceSpace.clear(l,s,p->true)&&l.getBlockState(base).is(Blocks.BRICKS),"obstruction retained");
        l.setBlock(base,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(io.github.whileaway.content.ShadowTraceSpace.clear(l,s,p->true),"clear again");
        AnnexNotebook.store(book,s,3);
        h.assertTrue(!io.github.whileaway.content.ShadowTraceNotebook.record(book,s),"completed comparison required");
        AnnexNotebook.store(book,s,7);
        AnnexNotebook.markEchoOffered(book,s);
        h.assertTrue(io.github.whileaway.content.ShadowTraceNotebook.record(book,s),"new local note");
        h.assertTrue(io.github.whileaway.content.ShadowTraceNotebook.recorded(book.copy(),s)&&!io.github.whileaway.content.ShadowTraceNotebook.record(book,s),"copy and duplicate");
        h.assertTrue(!io.github.whileaway.content.ShadowTraceNotebook.record(book,other),"no cross-site claim");
        AnnexNotebook.store(book,s,7);
        h.assertTrue(io.github.whileaway.content.ShadowTraceNotebook.recorded(book,s)&&AnnexNotebook.echoOffered(book,s),"same source read preserves both");
        AnnexNotebook.store(book,other,7);AnnexNotebook.store(book,s,7);
        h.assertTrue(!io.github.whileaway.content.ShadowTraceNotebook.recorded(book,s),"no stale observation revival");
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound("whileawayAnnex");t.putString("Flags","7");tag.put("whileawayAnnex",t);
        });
        h.assertTrue(!io.github.whileaway.content.ShadowTraceNotebook.record(book,s),"malformed source refused");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void annexRevisionPreservesPuzzleAndSealedSlots(GameTestHelper h){
        var site=place(h,true,true);
        var l=h.getLevel();
        h.assertTrue(l.getBlockState(site.at(6,8,7)).is(Blocks.WEATHERED_CUT_COPPER),"technical roof");
        h.assertTrue(l.getBlockState(site.at(4,1,0)).is(Blocks.POLISHED_DEEPSLATE),"entry pier");
        h.assertTrue(l.getBlockState(site.at(1,2,4)).is(Blocks.WEATHERED_COPPER),"booth equipment");
        h.assertTrue(AnnexObservation.paradoxSpaceClear(l,site),"clear apparition slots");
        h.assertTrue(AnnexObservation.compare(l,site,3)==3,"initial mismatch");
        var lever=site.at(7,1,7);
        ((LeverBlock)Blocks.LEVER).pull(l.getBlockState(lever),l,lever,null);
        h.assertTrue(AnnexObservation.compare(l,site,3)==7,"revised puzzle works");
        var damaged=site.at(0,3,7);
        l.setBlock(damaged,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!AnnexObservation.intact(l,site),"opened booth rejected");
        h.assertTrue(l.getBlockState(damaged).isAir(),"player change preserved");
        h.succeed();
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

    @GameTest(template="empty")
    public static void annexEchoOfferRecordIsSeparateAndSiteBound(GameTestHelper h){
        var site=place(h,false);
        var otherSite=new AnnexObservation.Site(site.origin().offset(100,0,0),site.turns());
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        AnnexNotebook.store(book,site,3);
        h.assertTrue(!AnnexNotebook.markEchoOffered(book,site),"unsolved cannot consume offer");
        AnnexNotebook.store(book,site,7);
        h.assertTrue(!AnnexNotebook.echoOffered(book,site),"solved without presentation remains eligible");
        h.assertTrue(AnnexNotebook.markEchoOffered(book,site),"first accepted offer");
        h.assertTrue(!AnnexNotebook.markEchoOffered(book,site),"no repeated offer record");
        AnnexNotebook.store(book,site,7);
        h.assertTrue(AnnexNotebook.echoOffered(book.copy(),site),"same-site record survives update and copy");
        h.assertTrue(!AnnexNotebook.echoOffered(book,otherSite),"other site cannot borrow offer");
        AnnexNotebook.store(book,otherSite,7);
        h.assertTrue(!AnnexNotebook.echoOffered(book,otherSite),"new record starts unoffered");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void annexParadoxRespectsActualRotatedBoothSpace(GameTestHelper h){
        var site=place(h,true);
        var l=h.getLevel();
        h.assertTrue(AnnexObservation.paradoxSpaceClear(l,site),"both original slots are clear");
        h.assertTrue(site.inCorridor(site.at(6,1,7)),"central corridor admitted");
        h.assertTrue(!site.inCorridor(site.figureBase(0)),"booth excluded");
        h.assertTrue(!site.inCorridor(site.at(6,1,0)),"exit excluded");
        h.assertTrue(site.window(site.at(4,2,8),0),"actual first window");
        h.assertTrue(!site.window(site.at(8,2,8),0),"opposite window is not first");
        var changed=site.figureBase(1).above();
        l.setBlock(changed,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!AnnexObservation.paradoxSpaceClear(l,site),"player fixture suppresses effect");
        h.assertTrue(l.getBlockState(changed).is(Blocks.BRICKS),"fixture remains unchanged");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void annexParadoxCoordinatesRoundTripInAllRotations(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(10,1,10));
        for(int t=0;t<4;t++){
            var site=new AnnexObservation.Site(origin,t);
            for(int x=0;x<13;x++)for(int y=0;y<6;y++)for(int z=0;z<15;z++){
                h.assertTrue(site.local(site.at(x,y,z)).equals(new BlockPos(x,y,z)),
                        "rotation "+t+" coordinate round trip");
            }
            h.assertTrue(site.figureBase(0).equals(site.at(2,1,8)),"first slot");
            h.assertTrue(site.figureBase(1).equals(site.at(10,1,8)),"second slot");
            h.assertTrue(site.inCorridor(site.at(5,1,4)),"corridor lower boundary");
            h.assertTrue(site.inCorridor(site.at(7,3,10)),"corridor upper boundary");
            h.assertTrue(!site.inCorridor(site.at(8,3,10)),"window excluded");
        }
        h.succeed();
    }
}
