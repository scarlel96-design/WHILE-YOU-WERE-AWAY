package io.github.whileaway;

import io.github.whileaway.entity.Listener;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class ListenerGameTests {
    @GameTest(template="empty")
    public static void listenerRegisteredAndUnboundEntityDiscards(GameTestHelper h){
        var l=h.getLevel();
        Listener mob=WhileAway.LISTENER.get().create(l);
        h.assertTrue(mob!=null,"entity registered");
        h.assertTrue(mob.getAttributeValue(Attributes.MAX_HEALTH)==18,"health");
        h.assertTrue(mob.getAttributeValue(Attributes.ATTACK_DAMAGE)==3,"damage");
        h.assertTrue(!mob.isPushable()&&!mob.canBeLeashed(),"no shove or leash");
        var p=h.absolutePos(new BlockPos(2,2,2));
        mob.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);
        mob.tick();
        h.assertTrue(mob.isRemoved(),"unbound entity cannot persist");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void listenerGroundGuardRejectsObstaclesWithoutChangingThem(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
        l.setBlock(p.below(),Blocks.STONE.defaultBlockState(),3);
        l.setBlock(p,Blocks.AIR.defaultBlockState(),3);
        l.setBlock(p.above(),Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(ListenerEvents.safeGround(l,p),"clear dry solid ground");
        l.setBlock(p.below(),Blocks.MAGMA_BLOCK.defaultBlockState(),3);
        h.assertTrue(!ListenerEvents.safeGround(l,p),"magma rejected");
        l.setBlock(p.below(),Blocks.STONE.defaultBlockState(),3);
        l.setBlock(p,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!ListenerEvents.safeGround(l,p),"occupied rejected");
        h.assertTrue(l.getBlockState(p).is(Blocks.BRICKS),"obstacle retained");
        l.setBlock(p,Blocks.AIR.defaultBlockState(),3);
        l.setBlock(p.below(),Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(!ListenerEvents.safeGround(l,p),"unsupported rejected");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void listenerPathGuardDoesNotRequestDistantChunksOrRepairWetGround(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
        var far=p.offset(1000000,0,1000000);
        h.assertTrue(!ListenerEvents.loaded(l,far),"far chunk absent");
        h.assertTrue(!ListenerEvents.loadedCorridor(l,p,far),"out of range refused");
        h.assertTrue(!ListenerEvents.loaded(l,far),"no far chunk requested");
        l.setBlock(p.below(),Blocks.STONE.defaultBlockState(),3);
        l.setBlock(p,Blocks.AIR.defaultBlockState(),3);
        l.setBlock(p.above(),Blocks.WATER.defaultBlockState(),3);
        h.assertTrue(!ListenerEvents.safeGround(l,p),"wet headroom refused");
        h.assertTrue(l.getBlockState(p.above()).is(Blocks.WATER),"water retained");
        l.setBlock(p.above(),Blocks.AIR.defaultBlockState(),3);
        l.setBlock(p.below(),Blocks.MAGMA_BLOCK.defaultBlockState(),3);
        h.assertTrue(!ListenerEvents.safeGround(l,p),"unsafe floor refused");
        h.assertTrue(l.getBlockState(p.below()).is(Blocks.MAGMA_BLOCK),"floor retained");
        h.succeed();
    }
}
