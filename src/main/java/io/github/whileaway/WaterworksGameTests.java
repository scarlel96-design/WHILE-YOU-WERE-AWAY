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
public final class WaterworksGameTests {
    @GameTest(template="empty")
    public static void rotatedWaterworksReproduction(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(15,1,2));
        var template=l.getStructureManager().get(WhileAway.id("waterworks")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"placed");
        var box=new BoundingBox(o.getX()-10,o.getY(),o.getZ(),o.getX(),o.getY()+7,o.getZ()+10);
        var s=WaterworksObservation.inspect(l,box);
        h.assertTrue(s!=null&&s.turns()==1,"rotated site");
        h.assertTrue(WaterworksObservation.level(l,s.inlet())==1&&WaterworksObservation.level(l,s.outlet())==3,"initial mismatch");
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var post=new PostObservation.Site(o.offset(200,0,0),0);
        PostNotebook.record(book,post,1);PostNotebook.record(book,post,2);
        h.assertTrue(!WaterworksNotebook.record(book,s,3)&&!WaterworksNotebook.reproduce(l,book,s),"no bypass");
        WaterworksNotebook.record(book,s,2);WaterworksNotebook.record(book,s,1);
        h.assertTrue(!WaterworksNotebook.reproduce(l,book,s),"initial mismatch refused");
        h.assertTrue(!WaterworksNotebook.recordBackflow(l,book,s),"reproduction required");
        l.setBlock(s.inlet(),Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL,3),3);
        l.setBlock(s.outlet(),Blocks.LAVA_CAULDRON.defaultBlockState(),3);
        h.assertTrue(!WaterworksNotebook.reproduce(l,book,s)&&l.getBlockState(s.outlet()).is(Blocks.LAVA_CAULDRON),"wrong fluid retained");
        l.setBlock(s.outlet(),Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL,1),3);
        var obstruction=s.at(5,2,5);l.setBlock(obstruction,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!WaterworksNotebook.reproduce(l,book,s)&&l.getBlockState(obstruction).is(Blocks.BRICKS),"blocked route retained");
        l.setBlock(obstruction,Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(WaterworksNotebook.reproduce(l,book,s)&&WaterworksNotebook.reproduced(book.copy(),s),"actual states reproduced");
        h.assertTrue(!WaterworksNotebook.reproduce(l,book,s)&&WaterworksObservation.level(l,s.inlet())==3&&WaterworksObservation.level(l,s.outlet())==1,"no writes or replay");
        h.assertTrue(WaterworksObservation.flowClear(l,s)&&WaterworksNotebook.mayObserveBackflow(book,s),"clear flow and legacy reproduction");
        var flowBlock=s.at(3,2,5);
        l.setBlock(flowBlock,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!WaterworksNotebook.recordBackflow(l,book,s)&&l.getBlockState(flowBlock).is(Blocks.BRICKS),"flow obstruction retained");
        l.setBlock(flowBlock,Blocks.AIR.defaultBlockState(),3);
        l.setBlock(s.outlet(),Blocks.CAULDRON.defaultBlockState(),3);
        h.assertTrue(!WaterworksNotebook.recordBackflow(l,book,s),"live levels required");
        l.setBlock(s.outlet(),Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL,1),3);
        h.assertTrue(WaterworksNotebook.recordBackflow(l,book,s)&&WaterworksNotebook.backflowRecorded(book.copy(),s),"typed result survives copy");
        h.assertTrue(!WaterworksNotebook.recordBackflow(l,book,s)&&WaterworksObservation.matches(l,s),"no repeat or fluid write");
        WaterworksNotebook.record(book,new WaterworksObservation.Site(o.offset(128,0,0),0),1);
        h.assertTrue(!WaterworksNotebook.backflowRecorded(book,s),"no cross-site witness");
        h.assertTrue(!WaterworksNotebook.reproduced(book,s)&&PostNotebook.completed(book).equals(post),"independent records");
        h.succeed();
    }
}
