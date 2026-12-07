package io.github.whileaway;

import io.github.whileaway.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class HomeEchoGameTests {
    @GameTest(template="empty")
    public static void replicaVolumeAndIndependentNotebook(GameTestHelper h){
        var l=h.getLevel();var d=h.absolutePos(new BlockPos(4,1,4));
        var player=d.south(4);var at=d.south(2);
        for(int z=-2;z<=4;z++){
            var p=d.south(z);
            l.setBlock(p.below(),Blocks.OAK_PLANKS.defaultBlockState(),3);
            for(int y=0;y<=2;y++)l.setBlock(p.above(y),Blocks.AIR.defaultBlockState(),3);
            if(z>=1)l.setBlock(p.above(3),Blocks.OAK_PLANKS.defaultBlockState(),3);
        }
        var door=Blocks.BIRCH_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH);
        l.setBlock(d,door,2);l.setBlock(d.above(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
        var s=ThresholdSpace.inspect(l,d,player,p->true);
        h.assertTrue(s!=null&&HomeEchoSpace.replica(s).equals(at)&&HomeEchoSpace.clear(l,s,player,p->true),"valid replica volume");
        h.assertTrue(!HomeEchoSpace.clear(l,s,at,p->true),"player overlap rejected");
        h.assertTrue(!HomeEchoSpace.clear(l,s,player,p->!p.equals(at.above(2))),"unloaded cell rejected");
        l.setBlock(at.above(),Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!HomeEchoSpace.clear(l,s,player,p->true)&&l.getBlockState(at.above()).is(Blocks.BRICKS),"obstruction retained");
        l.setBlock(at.above(),Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(HomeEchoSpace.clear(l,s,player,p->true)&&l.getBlockState(at).isAir()&&l.getBlockState(d).equals(door),"read only");
        var opened=door.setValue(DoorBlock.OPEN,true);
        l.setBlock(d,opened,2);l.setBlock(d.above(),opened.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
        h.assertTrue(!HomeEchoSpace.clear(l,s,player,p->true)&&l.getBlockState(d).equals(opened),"original door changes cancel");
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        WoodlandTrace.remember(book,1);
        h.assertTrue(!HomeEchoNotebook.remember(new ItemStack(Items.BOOK)),"wrong item refused");
        h.assertTrue(HomeEchoNotebook.remember(book)&&HomeEchoNotebook.recorded(book.copy()),"typed observation persists");
        h.assertTrue(!HomeEchoNotebook.remember(book)&&WoodlandTrace.methods(book)==1,"other evidence retained");
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->tag.putString("whileawayHomeEcho","true"));
        h.assertTrue(!HomeEchoNotebook.recorded(book),"invalid type rejected");
        h.succeed();
    }
}
