package io.github.whileaway;

import io.github.whileaway.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class LostPropertyGameTests {
    @GameTest(template="empty")
    public static void protectedNaturalLogRetainsObstruction(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(2,1,2));
        var s=new LostPropertyObservation.Site(o,0);
        var pos=s.at(6,1,6);
        for(int y=0;y<3;y++)l.setBlock(pos.above(y),Blocks.SPRUCE_LOG.defaultBlockState(),3);
        var template=l.getStructureManager().get(WhileAway.id("lost_property_depot")).orElseThrow();
        var settings=new StructurePlaceSettings().addProcessor(
                new net.minecraft.world.level.levelgen.structure.templatesystem.ProtectedBlockProcessor(
                net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,WhileAway.id("rail_site_protected"))));
        h.assertTrue(template.placeInWorld(l,o,o,settings,l.getRandom(),Block.UPDATE_ALL),"protected placement");
        for(int y=0;y<3;y++)h.assertTrue(l.getBlockState(pos.above(y)).is(Blocks.SPRUCE_LOG),"protected log retained");
        var box=new BoundingBox(o.getX(),o.getY(),o.getZ(),o.getX()+12,o.getY()+7,o.getZ()+12);
        h.assertTrue(LostPropertyObservation.inspect(l,box)==null,"strict signature refuses retained log");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void rotatedDepotThreeIndependentRecords(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(15,1,2));
        var template=l.getStructureManager().get(WhileAway.id("lost_property_depot")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"depot placed");
        var box=new BoundingBox(o.getX()-12,o.getY(),o.getZ(),o.getX(),o.getY()+7,o.getZ()+12);
        var s=LostPropertyObservation.inspect(l,box);
        h.assertTrue(s!=null&&s.turns()==1,"rotated intact depot");
        h.assertTrue(LostPropertyObservation.fact(s,s.first())==1&&LostPropertyObservation.fact(s,s.second())==2&&LostPropertyObservation.fact(s,s.third())==4,"three records");
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var post=new PostObservation.Site(o.offset(200,0,0),0);
        PostNotebook.record(book,post,1);PostNotebook.record(book,post,2);PostNotebook.recordEcho(book,post);
        h.assertTrue(!LostPropertyNotebook.record(book,s,3),"compound record refused");
        h.assertTrue(LostPropertyNotebook.record(book,s,4)&&LostPropertyNotebook.record(book,s,1),"any order");
        h.assertTrue(LostPropertyNotebook.completed(book)==null&&!LostPropertyNotebook.record(book,s,4),"incomplete and repeat");
        h.assertTrue(!LostPropertyNotebook.recordWitness(book,s),"three records required");
        h.assertTrue(LostPropertyNotebook.record(book,s,2)&&s.equals(LostPropertyNotebook.completed(book.copy())),"all records survive copy");
        h.assertTrue(LostPropertyNotebook.mayWitness(book,s)&&LostPropertyNotebook.recordWitness(book,s),"legacy complete record eligible");
        h.assertTrue(LostPropertyNotebook.witnessed(book.copy(),s)&&!LostPropertyNotebook.recordWitness(book,s),"typed copy and no replay");
        var obstruction=s.at(6,2,7);
        l.setBlock(obstruction,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(LostPropertyObservation.inspect(l,box)==null&&l.getBlockState(obstruction).is(Blocks.BRICKS),"obstruction preserved");
        h.assertTrue(s.equals(LostPropertyNotebook.completed(book)),"prior evidence retained");
        var other=new LostPropertyObservation.Site(o.offset(100,0,0),0);
        LostPropertyNotebook.record(book,other,2);
        h.assertTrue(LostPropertyNotebook.completed(book)==null&&LostPropertyNotebook.flags(book,s)==0,"no cross-site combination");
        h.assertTrue(!LostPropertyNotebook.witnessed(book,s)&&PostNotebook.echoed(book,post),"prior independent evidence retained");
        h.succeed();
    }
}
