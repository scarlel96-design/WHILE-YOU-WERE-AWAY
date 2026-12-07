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
}
