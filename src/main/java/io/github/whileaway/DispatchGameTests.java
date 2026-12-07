package io.github.whileaway;

import io.github.whileaway.content.DispatchObservation;
import io.github.whileaway.content.DispatchNotebook;
import io.github.whileaway.content.RailSurveyKit;
import io.github.whileaway.core.RailSurveyLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class DispatchGameTests {
    @GameTest(template="empty")
    public static void archiveRotationAndActualLampComparison(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(15,1,2));
        var template=l.getStructureManager().get(WhileAway.id("dispatch_archive")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"archive placed");
        var box=new BoundingBox(o.getX()-12,o.getY(),o.getZ(),o.getX(),o.getY()+7,o.getZ()+12);
        var s=DispatchObservation.inspect(l,box);
        h.assertTrue(s!=null&&s.turns()==1,"unique rotated records");
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        h.assertTrue(!DispatchNotebook.compare(book,s,true),"records required");
        h.assertTrue(DispatchNotebook.record(book,s,1)&&!DispatchNotebook.record(book,s,1),"duplicate ignored");
        h.assertTrue(DispatchNotebook.record(book,s,2),"both records");
        h.assertTrue(!DispatchObservation.matches(l,s),"both lamps off");
        var lever=s.at(3,1,8);((LeverBlock)Blocks.LEVER).pull(l.getBlockState(lever),l,lever,null);
        h.assertTrue(DispatchObservation.matches(l,s),"actual departure lamp on");
        h.assertTrue(DispatchNotebook.compare(book,s,DispatchObservation.matches(l,s)),"comparison");
        h.assertTrue(!DispatchNotebook.compare(book,s,true),"no repeated comparison");
        h.assertTrue(io.github.whileaway.content.MemoryFragmentSpace.clear(l,s,p->true),"authored rotated memory volume");
        h.assertTrue(!io.github.whileaway.content.MemoryFragmentSpace.clear(l,s,p->!p.equals(s.at(5,3,6))),"unloaded cell rejected");
        l.setBlock(s.at(5,3,6),Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!io.github.whileaway.content.MemoryFragmentSpace.clear(l,s,p->true)&&l.getBlockState(s.at(5,3,6)).is(Blocks.BRICKS),"side obstruction preserved");
        l.setBlock(s.at(5,3,6),Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(io.github.whileaway.content.MemoryFragmentSpace.clear(l,s,p->true),"restored volume");
        l.setBlock(s.at(6,1,6),Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(DispatchObservation.inspect(l,box)==null,"blocked route rejected");
        h.assertTrue(l.getBlockState(s.at(6,1,6)).is(Blocks.BRICKS),"player block preserved");
        h.assertTrue(DispatchNotebook.flags(book,s)==7,"prior evidence retained");h.succeed();
    }
    @GameTest(template="empty")
    public static void dispatchEchoCompletionIsSeparateFromComparison(GameTestHelper h){
        var s=new DispatchObservation.Site(h.absolutePos(BlockPos.ZERO),0);
        var other=new DispatchObservation.Site(s.origin().offset(100,0,0),0);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        h.assertTrue(!DispatchNotebook.completeEcho(book,s),"comparison required");
        DispatchNotebook.record(book,s,1);DispatchNotebook.record(book,s,2);
        DispatchNotebook.compare(book,s,true);
        h.assertTrue(!DispatchNotebook.echoCompleted(book,s),"legacy comparison remains eligible");
        h.assertTrue(DispatchNotebook.completeEcho(book,s),"complete only after echo");
        h.assertTrue(!DispatchNotebook.completeEcho(book,s),"idempotent");
        h.assertTrue(DispatchNotebook.echoCompleted(book.copy(),s),"copy retains completion");
        h.assertTrue(!DispatchNotebook.echoCompleted(book,other),"other site not completed");
        h.assertTrue(DispatchNotebook.flags(book,s)==7,"original record retained");
        DispatchNotebook.record(book,other,1);
        h.assertTrue(!DispatchNotebook.echoCompleted(book,other),"replacement clears old echo");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void collapseRecordRequiresCompletedEchoAndIsSiteLocal(GameTestHelper h){
        var o=h.absolutePos(BlockPos.ZERO);
        var s=new DispatchObservation.Site(o,0);var other=new DispatchObservation.Site(o.offset(100,0,0),1);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        DispatchNotebook.record(book,s,1);DispatchNotebook.record(book,s,2);DispatchNotebook.compare(book,s,true);
        h.assertTrue(!DispatchNotebook.recordCollapse(book,s,o.offset(64,0,0),0),"echo required");
        DispatchNotebook.completeEcho(book,s);
        h.assertTrue(s.equals(DispatchNotebook.completedSite(book)),"completed site");
        h.assertTrue(!DispatchNotebook.recordCollapse(book,other,o.offset(64,0,0),0),"other site refused");
        h.assertTrue(!DispatchNotebook.recordCollapse(book,s,o.offset(64,0,0),4),"rotation refused");
        h.assertTrue(DispatchNotebook.recordCollapse(book,s,o.offset(64,0,0),1),"recorded");
        h.assertTrue(!DispatchNotebook.recordCollapse(book,s,o.offset(80,0,0),2),"no overwrite");
        h.assertTrue(DispatchNotebook.collapseRecorded(book.copy(),s),"copy");
        h.assertTrue(DispatchNotebook.echoCompleted(book,s)&&RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"previous facts retained");
        DispatchNotebook.record(book,other,1);
        h.assertTrue(!DispatchNotebook.collapseRecorded(book,other),"replacement has no collapse");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void collapseReturnRequiresDepartureAndPreservesLegacyRecord(GameTestHelper h){
        var o=h.absolutePos(BlockPos.ZERO);
        var s=new DispatchObservation.Site(o,0);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        DispatchNotebook.record(book,s,1);DispatchNotebook.record(book,s,2);DispatchNotebook.compare(book,s,true);
        DispatchNotebook.completeEcho(book,s);DispatchNotebook.recordCollapse(book,s,o,2);
        var legacy=DispatchNotebook.collapseTrace(book);
        h.assertTrue(legacy!=null&&!legacy.departed()&&!legacy.examined(),"legacy defaults");
        h.assertTrue(!DispatchNotebook.examineCollapse(book,legacy),"no departure");
        h.assertTrue(!DispatchNotebook.noteCollapseDeparture(book,o.offset(47,0,0)),"too close");
        h.assertTrue(DispatchNotebook.noteCollapseDeparture(book,o.offset(48,0,0)),"departure recorded");
        var departed=DispatchNotebook.collapseTrace(book);
        h.assertTrue(departed.departed()&&!departed.examined()&&departed.turns()==2,"location retained");
        h.assertTrue(!DispatchNotebook.examineCollapse(book,legacy),"stale snapshot rejected");
        h.assertTrue(DispatchNotebook.examineCollapse(book,departed),"examined");
        h.assertTrue(!DispatchNotebook.examineCollapse(book,departed),"no repeated write");
        h.assertTrue(DispatchNotebook.collapseTrace(book.copy()).examined(),"copy retains investigation");
        h.assertTrue(DispatchNotebook.echoCompleted(book,s)&&RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"original evidence preserved");
        DispatchNotebook.record(book,new DispatchObservation.Site(o.offset(100,0,0),0),1);
        h.assertTrue(DispatchNotebook.collapseTrace(book)==null,"site replacement");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void emptyTrainRecordRequiresSameExaminedArchive(GameTestHelper h){
        var o=h.absolutePos(BlockPos.ZERO);var s=new DispatchObservation.Site(o,0);
        var other=new DispatchObservation.Site(o.offset(128,0,0),1);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        DispatchNotebook.record(book,s,1);DispatchNotebook.record(book,s,2);
        DispatchNotebook.compare(book,s,true);DispatchNotebook.completeEcho(book,s);
        DispatchNotebook.recordCollapse(book,s,o.offset(64,0,0),2);
        var initial=DispatchNotebook.collapseTrace(book);
        h.assertTrue(!DispatchNotebook.recordEmptyTrain(book,s,initial),"examined required");
        DispatchNotebook.noteCollapseDeparture(book,o);
        DispatchNotebook.examineCollapse(book,DispatchNotebook.collapseTrace(book));
        var examined=DispatchNotebook.collapseTrace(book);
        h.assertTrue(DispatchNotebook.mayRecordEmptyTrain(book),"eligible");
        h.assertTrue(!DispatchNotebook.recordEmptyTrain(book,other,examined),"wrong site refused");
        h.assertTrue(DispatchNotebook.recordEmptyTrain(book,s,examined),"recorded");
        h.assertTrue(!DispatchNotebook.recordEmptyTrain(book,s,examined),"duplicate refused");
        h.assertTrue(DispatchNotebook.emptyTrainRecorded(book.copy()),"copy retains record");
        h.assertTrue(DispatchNotebook.echoCompleted(book,s)&&DispatchNotebook.collapseTrace(book).examined()
                &&RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"original facts preserved");
        DispatchNotebook.record(book,other,1);
        h.assertTrue(!DispatchNotebook.emptyTrainRecorded(book)&&!DispatchNotebook.mayRecordEmptyTrain(book),"new site resets record");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void archiveNotebookIsSiteLocalAndRetainsPriorRecords(GameTestHelper h){
        var o=h.absolutePos(BlockPos.ZERO);
        var s=new DispatchObservation.Site(o,0);var other=new DispatchObservation.Site(o.offset(100,0,0),0);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        DispatchNotebook.record(book,s,1);DispatchNotebook.record(book,other,2);
        h.assertTrue(DispatchNotebook.flags(book,s)==0&&DispatchNotebook.flags(book,other)==2,"no cross-site combination");
        h.assertTrue(!DispatchNotebook.compare(book,other,true),"one record insufficient");
        DispatchNotebook.record(book,other,1);
        h.assertTrue(DispatchNotebook.compare(book,other,true),"complete");
        h.assertTrue(DispatchNotebook.flags(book.copy(),other)==7,"copy retains record");
        h.assertTrue(DispatchNotebook.flags(new ItemStack(WhileAway.RAIL_SURVEY_KIT.get()),other)==0,"independent item");
        h.assertTrue(RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"old evidence preserved");h.succeed();
    }
}
