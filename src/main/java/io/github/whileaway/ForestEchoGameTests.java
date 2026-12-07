package io.github.whileaway;

import io.github.whileaway.content.ForestEchoSpace;
import io.github.whileaway.content.HorizonGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class ForestEchoGameTests {
    @GameTest(template="empty")
    public static void woodlandGapRequiresTreeAndRetainsObstructions(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(4,1,4));int turns=1;
        for(int x=-1;x<=1;x++){
            var p=HorizonGeometry.at(o,turns,x,0,0);
            l.setBlock(p.below(),Blocks.GRASS_BLOCK.defaultBlockState(),3);
            for(int y=0;y<=3;y++)l.setBlock(p.above(y),Blocks.AIR.defaultBlockState(),3);
        }
        var tree=HorizonGeometry.at(o,turns,2,0,0);
        for(int y=0;y<3;y++)l.setBlock(tree.above(y),Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(!ForestEchoSpace.clear(l,o,turns,p->true),"tree evidence required");
        for(int y=0;y<3;y++)l.setBlock(tree.above(y),Blocks.OAK_LOG.defaultBlockState(),3);
        h.assertTrue(ForestEchoSpace.clear(l,o,turns,p->true),"rotated natural gap");
        h.assertTrue(!ForestEchoSpace.clear(l,o,turns,p->!p.equals(tree)),"unloaded tree refused");
        l.setBlock(o.above(2),Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!ForestEchoSpace.clear(l,o,turns,p->true)&&l.getBlockState(o.above(2)).is(Blocks.BRICKS),"obstruction retained");
        l.setBlock(o.above(2),Blocks.AIR.defaultBlockState(),3);
        l.setBlock(o.below(),Blocks.OAK_PLANKS.defaultBlockState(),3);
        h.assertTrue(!ForestEchoSpace.clear(l,o,turns,p->true)&&l.getBlockState(o.below()).is(Blocks.OAK_PLANKS),"built floor retained");
        h.succeed();
    }
}
