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
    public static void shadowComparisonWeatherRecheckRequiresCurrentRoof(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(15,1,2));
        var template=l.getStructureManager().get(WhileAway.id("weather_station_v2")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"station");
        var w=new WeatherObservation.Site(o,1);
        var s=new AnnexObservation.Site(o.offset(128,0,0),3);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        WeatherNotebook.record(book,w,1);WeatherNotebook.record(book,w,2);
        ViewpointTrace.record(book,w,1);ViewpointTrace.record(book,w,2);
        h.assertTrue(ViewpointTrace.compare(l,book,w),"live source observation");
        h.assertTrue(!ShadowComparison.recheckWeather(l,book,w),"annex source required");
        // Synthetic remote source for this isolated weather fixture.
        AnnexNotebook.store(book,s,7);ShadowTraceNotebook.record(book,s);
        var ceiling=ViewpointTrace.ceiling(w);
        l.setBlock(ceiling,Blocks.GLASS.defaultBlockState(),3);
        h.assertTrue(!ShadowComparison.recheckWeather(l,book,w)&&l.getBlockState(ceiling).is(Blocks.GLASS),"changed ceiling retained");
        l.setBlock(ceiling,Blocks.DARK_OAK_PLANKS.defaultBlockState(),3);
        h.assertTrue(!ShadowComparison.recheckWeather(l,book,new WeatherObservation.Site(o,0)),"wrong rotation rejected");
        h.assertTrue(ShadowComparison.recheckWeather(l,book,w)&&ShadowComparison.checks(book.copy())==2,"live weather recheck");
        h.assertTrue(!ShadowComparison.recheckWeather(l,book,w),"idempotent");
        // Fixture models a prior annex recheck, not a second live visit.
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound("whileawayShadowComparison");t.putInt("Checks",3);tag.put("whileawayShadowComparison",t);
        });
        h.assertTrue(ShadowComparison.checks(book.copy())==3,"combined typed state");
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound("whileawayShadowComparison");t.putString("Checks","3");tag.put("whileawayShadowComparison",t);
        });
        h.assertTrue(ShadowComparison.checks(book)==0,"malformed check mask rejected");
        h.assertTrue(ShadowComparison.recheckWeather(l,book,w),"fresh valid recheck");
        WeatherNotebook.recordAnomaly(book,w,7,0);
        h.assertTrue(ShadowComparison.checks(book)==2,"independent instrument observation preserves recheck");
        WeatherNotebook.record(book,new WeatherObservation.Site(o.offset(256,0,0),0),1);
        WeatherNotebook.record(book,w,1);WeatherNotebook.record(book,w,2);
        ViewpointTrace.record(book,w,1);ViewpointTrace.record(book,w,2);ViewpointTrace.compare(l,book,w);
        h.assertTrue(ShadowComparison.checks(book)==0&&ShadowTraceNotebook.recorded(book,s),"source replacement clears only comparison");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void viewpointRevisionRequiresActualRoofAndIndependentPlates(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(15,1,2));
        var settings=new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90);
        var old=l.getStructureManager().get(WhileAway.id("weather_station")).orElseThrow();
        h.assertTrue(old.placeInWorld(l,o,o,settings,l.getRandom(),Block.UPDATE_ALL),"legacy template");
        var s=new WeatherObservation.Site(o,1);
        h.assertTrue(WeatherObservation.intact(l,s)&&!ViewpointTrace.plates(l,s),"legacy still usable without clue");
        var revised=l.getStructureManager().get(WhileAway.id("weather_station_v2")).orElseThrow();
        h.assertTrue(revised.placeInWorld(l,o,o,settings,l.getRandom(),Block.UPDATE_ALL),"revision placed");
        h.assertTrue(ViewpointTrace.plates(l,s)&&ViewpointTrace.obstructed(l,s),"rotated claimed view obstructed");
        h.assertTrue(ViewpointTrace.eye(s).equals(o.offset(-6,6,6))&&ViewpointTrace.ceiling(s).equals(o.offset(-6,5,6)),"local rotation");
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        h.assertTrue(!ViewpointTrace.record(book,s,1),"ordinary source required");
        WeatherNotebook.record(book,s,1);WeatherNotebook.record(book,s,2);
        WeatherNotebook.recordAnomaly(book,s,7,0);
        h.assertTrue(!ViewpointTrace.compare(l,book,s)&&!ViewpointTrace.record(book,s,4),"no bypass");
        h.assertTrue(ViewpointTrace.record(book,s,2)&&!ViewpointTrace.compare(l,book,s),"both plates needed");
        h.assertTrue(ViewpointTrace.record(book,s,1)&&!ViewpointTrace.record(book,s,1),"idempotent notes");
        var roof=ViewpointTrace.eye(s);var ceiling=ViewpointTrace.ceiling(s);
        l.setBlock(roof,Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(!ViewpointTrace.compare(l,book,s)&&l.getBlockState(roof).isAir(),"changed roof retained");
        l.setBlock(roof,Blocks.WEATHERED_CUT_COPPER.defaultBlockState(),3);
        l.setBlock(ceiling,Blocks.GLASS.defaultBlockState(),3);
        h.assertTrue(!ViewpointTrace.compare(l,book,s)&&l.getBlockState(ceiling).is(Blocks.GLASS),"changed ceiling retained");
        l.setBlock(ceiling,Blocks.DARK_OAK_PLANKS.defaultBlockState(),3);
        h.assertTrue(ViewpointTrace.compare(l,book,s)&&ViewpointTrace.flags(book.copy(),s)==7,"typed observed contradiction");
        h.assertTrue(!ViewpointTrace.compare(l,book,s)&&WeatherNotebook.reading(book,s).equals(new WeatherNotebook.Reading(7,0)),"no duplicate, instrument data retained");
        var other=new WeatherObservation.Site(o.offset(128,0,0),0);
        WeatherNotebook.record(book,other,1);
        WeatherNotebook.record(book,s,1);WeatherNotebook.record(book,s,2);
        h.assertTrue(ViewpointTrace.flags(book,s)==0&&RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"source reset preserves unrelated notes");
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound("whileawayWeatherStation");t.putString("Viewpoint","7");tag.put("whileawayWeatherStation",t);
        });
        h.assertTrue(ViewpointTrace.flags(book,s)==0,"invalid type rejected");
        h.succeed();
    }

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
    @GameTest(template="empty")
    public static void fieldComparisonRequiresIndependentCompleteRecordsAndNeverWrites(GameTestHelper h){
        var o=h.absolutePos(BlockPos.ZERO);
        var weather=new WeatherObservation.Site(o,0);
        var dispatch=new DispatchObservation.Site(o.offset(128,0,0),1);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        RailSurveyKit.remember(book,RailSurveyLogic.Observation.SIGNAL_OFFICE);
        DispatchNotebook.record(book,dispatch,1);DispatchNotebook.record(book,dispatch,2);
        DispatchNotebook.compare(book,dispatch,true);DispatchNotebook.completeEcho(book,dispatch);
        h.assertTrue(FieldComparison.inspect(book)==null,"weather missing");
        WeatherNotebook.record(book,weather,1);WeatherNotebook.record(book,weather,2);
        h.assertTrue(FieldComparison.inspect(book)==null,"instrument observation required");
        WeatherNotebook.recordAnomaly(book,weather,7,3);
        var before=book.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        var result=FieldComparison.inspect(book);
        h.assertTrue(result!=null&&result.weather().equals(weather)&&result.dispatch().equals(dispatch)
                &&result.reading().initial()==7&&result.reading().last()==3
                &&result.clockGapMinutes()==270&&!result.emptyTrain(),"independent facts");
        h.assertTrue(result.equals(FieldComparison.inspect(book.copy())),"copy derives same facts");
        h.assertTrue(before.equals(book.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA)),"comparison read-only");
        h.assertTrue(RailSurveyKit.observations(book)==RailSurveyLogic.OFFICE_FLAG,"older evidence preserved");
        WeatherNotebook.record(book,new WeatherObservation.Site(o.offset(256,0,0),0),1);
        h.assertTrue(FieldComparison.inspect(book)==null,"replacement invalidates comparison");
        WeatherNotebook.record(book,weather,1);WeatherNotebook.record(book,weather,2);
        WeatherNotebook.recordAnomaly(book,weather,0,0);
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound("whileawayWeatherStation");t.putString("AnomalyFinal","0");tag.put("whileawayWeatherStation",t);
        });
        h.assertTrue(FieldComparison.inspect(book)==null,"malformed reading rejected");
        h.succeed();
    }
}
