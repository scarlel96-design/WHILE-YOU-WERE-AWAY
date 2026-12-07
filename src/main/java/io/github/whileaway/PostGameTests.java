package io.github.whileaway;

import io.github.whileaway.content.*;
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
public final class PostGameTests {
    @GameTest(template="empty")
    public static void postOfficeRotatedRecordsAndIndependentNotebook(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(17,1,2));
        var template=l.getStructureManager().get(WhileAway.id("post_sorting_office")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"post placed");
        var box=new BoundingBox(o.getX()-14,o.getY(),o.getZ(),o.getX(),o.getY()+9,o.getZ()+14);
        var s=PostObservation.inspect(l,box);
        h.assertTrue(s!=null&&s.turns()==1,"rotated intact post office");
        h.assertTrue(PostObservation.fact(s,s.first())==1&&PostObservation.fact(s,s.second())==2,"record positions");
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        var w=new WeatherObservation.Site(o.offset(200,0,0),0);
        WeatherNotebook.record(book,w,1);WeatherNotebook.record(book,w,2);
        WeatherNotebook.recordAnomaly(book,w,7,4);
        h.assertTrue(PostNotebook.record(book,s,1)&&!PostNotebook.record(book,s,1),"duplicate refused");
        h.assertTrue(PostNotebook.completed(book)==null,"one record not complete");
        h.assertTrue(!PostNotebook.recordEcho(book,s),"pair required");
        h.assertTrue(PostNotebook.record(book,s,2)&&s.equals(PostNotebook.completed(book.copy())),"paired records");
        h.assertTrue(PostObservation.echoReady(l,s)&&PostNotebook.mayEcho(book,s),"closed storage and paired records");
        h.assertTrue(PostNotebook.recordEcho(book,s)&&PostNotebook.echoed(book.copy(),s),"echo recorded once");
        h.assertTrue(!PostNotebook.recordEcho(book,s),"repeat refused");
        var barrel=s.leftBarrel();
        l.setBlock(barrel,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.OPEN,true),3);
        h.assertTrue(!PostObservation.echoReady(l,s)&&l.getBlockState(barrel).getValue(BarrelBlock.OPEN),"open barrel preserved");
        var obstruction=s.at(6,2,7);
        l.setBlock(obstruction,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(PostObservation.inspect(l,box)==null,"obstructed aisle rejected");
        h.assertTrue(l.getBlockState(obstruction).is(Blocks.BRICKS),"obstruction retained");
        l.setBlock(obstruction,Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true),3);
        h.assertTrue(PostObservation.inspect(l,box)==null,"foliage obstruction is still rejected");
        h.assertTrue(l.getBlockState(obstruction).is(Blocks.SPRUCE_LEAVES),"foliage is never repaired at runtime");
        h.assertTrue(s.equals(PostNotebook.completed(book)),"prior record retained");
        var other=new PostObservation.Site(o.offset(100,0,0),0);
        PostNotebook.record(book,other,1);
        h.assertTrue(PostNotebook.flags(book,s)==0&&PostNotebook.completed(book)==null&&!PostNotebook.echoed(book,s),"no cross-site combination");
        h.assertTrue(RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG
                &&new WeatherNotebook.Reading(7,4).equals(WeatherNotebook.reading(book,w)),"other facts retained");
        h.succeed();
    }
}
