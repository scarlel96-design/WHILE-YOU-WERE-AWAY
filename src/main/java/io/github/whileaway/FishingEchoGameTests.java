package io.github.whileaway;

import io.github.whileaway.content.FishingEchoSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class FishingEchoGameTests {
    @GameTest(template="empty")
    public static void sevenCellWaterlineRejectsObstructionAndUnloadedCell(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(8,3,2));
        var hook=p.offset(0,0,5);var line=FishingEchoSpace.propose(p,hook);
        h.assertTrue(line!=null&&line.center().equals(hook.offset(0,0,4)),"far side of cast");
        h.assertTrue(FishingEchoSpace.separate(line,hook)&&!FishingEchoSpace.separate(line,line.center()),"float separation");
        for(int i=-3;i<=3;i++){
            var at=line.at(i);
            l.setBlock(at.below(),Blocks.WATER.defaultBlockState(),Block.UPDATE_ALL);
            l.setBlock(at,Blocks.WATER.defaultBlockState(),Block.UPDATE_ALL);
            l.setBlock(at.above(),Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        }
        h.assertTrue(FishingEchoSpace.clear(l,line,q->true),"seven source-water cells");
        h.assertTrue(FishingEchoSpace.surface(l,line.center().above(),q->true).equals(line.center()),"surface below float");
        var at=line.at(2);
        h.assertTrue(!FishingEchoSpace.clear(l,line,q->!q.equals(at.below())),"unloaded depth rejected");
        l.setBlock(at.above(),Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!FishingEchoSpace.clear(l,line,q->true)&&l.getBlockState(at.above()).is(Blocks.BRICKS),"changed blocks preserved");
        l.setBlock(at.above(),Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        l.setBlock(at.below(),Blocks.STONE.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!FishingEchoSpace.clear(l,line,q->true),"shallow water rejected");
        h.assertTrue(FishingEchoSpace.propose(p,p.offset(0,0,2))==null&&FishingEchoSpace.propose(p,p.offset(0,0,10))==null,"cast bounds");
        h.succeed();
    }
}
