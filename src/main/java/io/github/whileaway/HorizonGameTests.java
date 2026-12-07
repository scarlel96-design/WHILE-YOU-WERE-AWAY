package io.github.whileaway;

import io.github.whileaway.content.AnnexNotebook;
import io.github.whileaway.content.AnnexObservation;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.content.HorizonTrace;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import io.github.whileaway.content.RailSurveyKit;
import io.github.whileaway.content.ShelterNotebook;
import io.github.whileaway.content.ShelterObservation;
import io.github.whileaway.core.RailSurveyLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class HorizonGameTests {
    @GameTest(template="empty")
    public static void horizonVolumeChecksAllRotationsAndDoesNotLoadRejectedChunks(GameTestHelper h){
        var l=h.getLevel();
        var origin=h.absolutePos(new BlockPos(1,60,1));
        for(int turns=0;turns<4;turns++){
            final int t=turns;
            var expected=switch(t){
                case 0 -> origin.offset(32,22,48);
                case 1 -> origin.offset(-48,22,32);
                case 2 -> origin.offset(-32,22,-48);
                default -> origin.offset(48,22,-32);
            };
            h.assertTrue(HorizonGeometry.at(origin,t,32,22,48).equals(expected),"rotation");
            var visited=new java.util.HashSet<BlockPos>();
            // Reject the first query before a heightmap or chunk access.
            h.assertTrue(!HorizonGeometry.clear(l,origin,t,p->{visited.add(p);return false;}),
                    "unloaded volume rejected");
            h.assertTrue(visited.size()==1,"short circuit");
        }
        h.assertTrue(HorizonGeometry.within(origin,origin.offset(16,0,0)),"boundary");
        h.assertTrue(!HorizonGeometry.within(origin,origin.offset(17,0,0)),"departure");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void horizonChecksRealHeightmapAndPreservesBlocks(GameTestHelper h){
        var l=h.getLevel();
        var origin=h.absolutePos(new BlockPos(1,70,1));
        var obstacle=HorizonGeometry.at(origin,0,-32,22,45);
        l.getChunk(obstacle.getX()>>4,obstacle.getZ()>>4);
        l.setBlock(obstacle,Blocks.BRICKS.defaultBlockState(),3);
        try{
            h.assertTrue(!HorizonGeometry.clear(l,origin,0,p->p.equals(obstacle)),
                    "actual obstruction rejected");
            h.assertTrue(l.getBlockState(obstacle).is(Blocks.BRICKS),"existing block retained");
        }finally{l.setBlock(obstacle,Blocks.AIR.defaultBlockState(),3);}
        h.succeed();
    }
    @GameTest(template="empty")
    public static void horizonRecordIsItemLocalAndRetainsPreviousEvidence(GameTestHelper h){
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var other=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var origin=h.absolutePos(new BlockPos(1,1,1));
        var annex=new AnnexObservation.Site(origin,0);
        var shelter=new ShelterObservation.Site(origin.offset(128,0,0),0);
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        AnnexNotebook.store(book,annex,3);ShelterNotebook.store(book,shelter,3);
        h.assertTrue(!ShelterNotebook.awayFromRecordedSites(book,origin.offset(63,0,0)),"near annex");
        h.assertTrue(ShelterNotebook.awayFromRecordedSites(book,origin.offset(64,0,0)),"away from both");
        h.assertTrue(!ShelterNotebook.awayFromRecordedSites(book,shelter.origin()),"near shelter");
        h.assertTrue(!ShelterNotebook.horizonRecorded(book),"initially blank");
        ShelterNotebook.recordHorizon(book);
        h.assertTrue(ShelterNotebook.horizonRecorded(book.copy()),"record survives copy");
        h.assertTrue(!ShelterNotebook.horizonRecorded(other),"other item unaffected");
        h.assertTrue(ShelterNotebook.compared(book),"comparison retained");
        h.assertTrue(RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"rail evidence retained");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void traceCompletionAndDepartureAreBoundToTheOriginalNotebook(GameTestHelper h){
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var other=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var origin=h.absolutePos(new BlockPos(1,1,1));
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        AnnexNotebook.store(book,new AnnexObservation.Site(origin,0),3);
        ShelterNotebook.store(book,new ShelterObservation.Site(origin.offset(128,0,0),0),3);
        HorizonTrace.complete(book,origin,2);
        var r=HorizonTrace.read(book);
        h.assertTrue(r!=null&&r.origin().equals(origin)&&r.turns()==2&&!r.departed(),"atomic spatial record");
        h.assertTrue(ShelterNotebook.horizonRecorded(book),"completion bit retained");
        h.assertTrue(!HorizonTrace.near(r,origin),"must depart first");
        h.assertTrue(!HorizonTrace.noteDeparture(book,origin.offset(47,0,0)),"47 blocks insufficient");
        h.assertTrue(HorizonTrace.noteDeparture(book,origin.offset(48,0,0)),"48 block departure");
        h.assertTrue(!HorizonTrace.noteDeparture(book,origin.offset(49,0,0)),"departure idempotent");
        var copy=book.copy();
        h.assertTrue(HorizonTrace.near(HorizonTrace.read(copy),origin.offset(12,0,0)),"return boundary");
        h.assertTrue(!HorizonTrace.near(HorizonTrace.read(copy),origin.offset(13,0,0)),"outside return boundary");
        HorizonTrace.complete(book,origin.offset(200,0,0),0);
        h.assertTrue(HorizonTrace.read(book).origin().equals(origin),"no overwrite");
        h.assertTrue(HorizonTrace.read(other)==null,"independent notebook");
        h.assertTrue(ShelterNotebook.compared(book)&&RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,
                "existing facility records preserved");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void legacyOrMalformedTraceDoesNotInventAWorldLocation(GameTestHelper h){
        var legacy=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        ShelterNotebook.recordHorizon(legacy);
        h.assertTrue(HorizonTrace.read(legacy)==null,"legacy boolean has no coordinates");
        HorizonTrace.complete(legacy,h.absolutePos(BlockPos.ZERO),1);
        h.assertTrue(HorizonTrace.read(legacy)==null,"no fabricated legacy location");
        CustomData.update(DataComponents.CUSTOM_DATA,legacy,tag->{
            var bad=new CompoundTag();
            bad.putLong("Origin",0L);bad.putInt("Turns",4);bad.putBoolean("Departed",true);
            tag.put("whileawayHorizonTrace",bad);
        });
        h.assertTrue(HorizonTrace.read(legacy)==null,"bad rotation rejected");
        CustomData.update(DataComponents.CUSTOM_DATA,legacy,tag->{
            var bad=new CompoundTag();
            bad.putString("Origin","invalid");bad.putInt("Turns",0);bad.putBoolean("Departed",true);
            tag.put("whileawayHorizonTrace",bad);
        });
        h.assertTrue(HorizonTrace.read(legacy)==null,"bad coordinate type rejected");
        h.succeed();
    }
}
