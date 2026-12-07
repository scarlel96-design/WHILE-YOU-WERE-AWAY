package io.github.whileaway;

import io.github.whileaway.content.ThresholdSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class ThresholdGameTests {
    @GameTest(template="empty")
    public static void closedDoorAndBedRemainUntouched(GameTestHelper h){
        var l=h.getLevel();var d=h.absolutePos(new BlockPos(4,1,4));var in=d.south();var player=in.south();
        var b=player.east();
        for(var p:java.util.List.of(in,player,d.north(),d.north(2))){
            l.setBlock(p.below(),Blocks.OAK_PLANKS.defaultBlockState(),3);
            l.setBlock(p,Blocks.AIR.defaultBlockState(),3);
            l.setBlock(p.above(),Blocks.AIR.defaultBlockState(),3);
        }
        for(var p:java.util.List.of(in,player,b))l.setBlock(p.above(3),Blocks.OAK_PLANKS.defaultBlockState(),3);
        l.setBlock(b.below(),Blocks.OAK_PLANKS.defaultBlockState(),3);
        l.setBlock(b.east().below(),Blocks.OAK_PLANKS.defaultBlockState(),3);
        var bed=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.EAST).setValue(BedBlock.PART,BedPart.FOOT);
        l.setBlock(b,bed,2);l.setBlock(b.east(),bed.setValue(BedBlock.PART,BedPart.HEAD),2);
        h.assertTrue(ThresholdSpace.bed(l,b,p->true)&&ThresholdSpace.bed(l,b.east(),p->true),"paired bed");
        h.assertTrue(!ThresholdSpace.bed(l,b,p->!p.equals(b.east())),"unloaded bed half rejected");
        l.setBlock(d.below(),Blocks.OAK_PLANKS.defaultBlockState(),3);
        var door=Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH);
        l.setBlock(d,door,2);l.setBlock(d.above(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
        var found=ThresholdSpace.inspect(l,d,player,p->true);
        h.assertTrue(found!=null&&found.inside()==Direction.SOUTH,"closed familiar door");
        h.assertTrue(!ThresholdSpace.roof(l,in,p->!p.equals(in.above(2))),"unloaded roof refused");
        h.assertTrue(ThresholdSpace.inspect(l,d,player,p->!p.equals(d.north()))==null,"unloaded exterior refused");
        h.assertTrue(l.getBlockState(d).equals(door)&&l.getBlockState(b).equals(bed),"read only");
        var open=door.setValue(DoorBlock.OPEN,true);
        l.setBlock(d,open,2);l.setBlock(d.above(),open.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
        h.assertTrue(ThresholdSpace.inspect(l,d,player,p->true)==null&&l.getBlockState(d).equals(open),"open door cancels without closing");
        h.succeed();
    }
}
