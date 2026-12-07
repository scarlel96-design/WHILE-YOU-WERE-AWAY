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
public final class WeatherGameTests {
    @GameTest(template="empty")
    public static void weatherStationRotatedRecordsAndObstruction(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(15,1,2));
        var template=l.getStructureManager().get(WhileAway.id("weather_station")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"weather placed");
        var box=new BoundingBox(o.getX()-12,o.getY(),o.getZ(),o.getX(),o.getY()+8,o.getZ()+12);
        var s=WeatherObservation.inspect(l,box);
        h.assertTrue(s!=null&&s.turns()==1,"rotated intact station");
        h.assertTrue(WeatherObservation.fact(s,s.first())==1&&WeatherObservation.fact(s,s.second())==2,"record positions");
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        h.assertTrue(WeatherNotebook.record(book,s,1)&&!WeatherNotebook.record(book,s,1),"one record");
        h.assertTrue(WeatherNotebook.record(book,s,2)&&WeatherNotebook.flags(book.copy(),s)==3,"paired records");
        l.setBlock(s.at(6,1,6),Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(WeatherObservation.inspect(l,box)==null,"blocked center refused");
        h.assertTrue(l.getBlockState(s.at(6,1,6)).is(Blocks.BRICKS),"no repair");
        h.assertTrue(WeatherNotebook.flags(book,s)==3,"prior facts retained");
        var other=new WeatherObservation.Site(o.offset(100,0,0),0);
        h.assertTrue(WeatherNotebook.record(book,other,1)&&WeatherNotebook.flags(book,s)==0
                &&WeatherNotebook.flags(book,other)==1,"no cross-site pairing");
        h.assertTrue(RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"rail evidence retained");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void weatherDetectorAndAnomalyRecordAreIndependent(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(15,1,2));
        var template=l.getStructureManager().get(WhileAway.id("weather_station")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"station");
        var s=new WeatherObservation.Site(o,1);var p=s.detector();
        var power=net.minecraft.world.level.block.state.properties.BlockStateProperties.POWER;
        var inverted=net.minecraft.world.level.block.state.properties.BlockStateProperties.INVERTED;
        l.setBlock(p,Blocks.DAYLIGHT_DETECTOR.defaultBlockState().setValue(power,7),3);
        h.assertTrue(WeatherObservation.detectorPower(l,s)==7&&WeatherObservation.roomClear(l,s),"real device and clear volume");
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        h.assertTrue(!WeatherNotebook.recordAnomaly(book,s,7,0),"logs required");
        WeatherNotebook.record(book,s,1);WeatherNotebook.record(book,s,2);
        h.assertTrue(WeatherNotebook.mayObserve(book,s),"legacy paired logs eligible");
        h.assertTrue(!WeatherNotebook.recordAnomaly(book,s,-1,0)&&!WeatherNotebook.recordAnomaly(book,s,7,16),"invalid samples");
        h.assertTrue(WeatherNotebook.recordAnomaly(book,s,7,0),"record real readings");
        h.assertTrue(!WeatherNotebook.recordAnomaly(book,s,4,4),"no repeat");
        h.assertTrue(new WeatherNotebook.Reading(7,0).equals(WeatherNotebook.reading(book.copy(),s)),"copy");
        l.setBlock(p,Blocks.DAYLIGHT_DETECTOR.defaultBlockState().setValue(inverted,true),3);
        h.assertTrue(WeatherObservation.detectorPower(l,s)==-1,"inverted equipment refused");
        h.assertTrue(l.getBlockState(p).getValue(inverted),"equipment preserved");
        var obstruction=s.at(5,2,5);l.setBlock(obstruction,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!WeatherObservation.roomClear(l,s)&&l.getBlockState(obstruction).is(Blocks.BRICKS),"volume obstruction retained");
        var other=new WeatherObservation.Site(o.offset(100,0,0),0);
        WeatherNotebook.record(book,other,1);
        h.assertTrue(WeatherNotebook.reading(book,s)==null&&!WeatherNotebook.mayObserve(book,other),"other site clears reading");
        h.succeed();
    }
}
