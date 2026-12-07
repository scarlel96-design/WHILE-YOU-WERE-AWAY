package io.github.whileaway;

import io.github.whileaway.content.DeepEchoSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class DeepEchoGameTests {
    @GameTest(template="empty")
    public static void deepEchoRecognizesRotatedAlcoveAndRejectsAlteredBlocks(GameTestHelper h){
        var l=h.getLevel();
        var origin=h.absolutePos(new BlockPos(5,3,5));
        int turns=1;
        for(int a=-1;a<=1;a++){
            for(int f=0;f<=1;f++){
                for(int y:new int[]{-1,3})
                    l.setBlock(DeepEchoSpace.at(origin,turns,a,y,f),Blocks.DEEPSLATE.defaultBlockState(),3);
                for(int y=0;y<3;y++)
                    l.setBlock(DeepEchoSpace.at(origin,turns,a,y,f),Blocks.AIR.defaultBlockState(),3);
            }
            for(int y=0;y<3;y++)
                l.setBlock(DeepEchoSpace.at(origin,turns,a,y,2),Blocks.TUFF.defaultBlockState(),3);
        }
        h.assertTrue(DeepEchoSpace.shapeClear(l,origin,turns,l::hasChunkAt),"rotated rock alcove");
        var altered=DeepEchoSpace.at(origin,turns,1,1,0);
        l.setBlock(altered,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!DeepEchoSpace.shapeClear(l,origin,turns,l::hasChunkAt),"occupied air rejected");
        h.assertTrue(l.getBlockState(altered).is(Blocks.BRICKS),"player block preserved");
        l.setBlock(altered,Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(!DeepEchoSpace.shapeClear(l,origin,turns,p->!p.equals(altered)),"unloaded cell rejected");
        h.assertTrue(!DeepEchoSpace.shapeClear(l,origin,4,l::hasChunkAt),"invalid rotation");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void deepEchoOnlyCountsConfirmedRockRemoval(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
        var rock=Blocks.DEEPSLATE.defaultBlockState();
        l.setBlock(p,rock,3);
        h.assertTrue(!DeepEchoSpace.confirmedRemoval(l,p,rock,l::hasChunkAt),"unchanged rock rejected");
        l.setBlock(p,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!DeepEchoSpace.confirmedRemoval(l,p,rock,l::hasChunkAt),"nonair replacement rejected");
        l.setBlock(p,Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(DeepEchoSpace.confirmedRemoval(l,p,rock,l::hasChunkAt),"actual removal");
        h.assertTrue(!DeepEchoSpace.confirmedRemoval(l,p,Blocks.BRICKS.defaultBlockState(),l::hasChunkAt),"nonrock rejected");
        h.assertTrue(!DeepEchoSpace.confirmedRemoval(l,p,rock,pos->false),"unloaded rejected");
        h.succeed();
    }
}
