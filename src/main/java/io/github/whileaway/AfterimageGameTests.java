package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class AfterimageGameTests {
    @GameTest(template="empty") public static void afterimageRegistrationAndUnboundRemoval(GameTestHelper h){
        var l=h.getLevel();var mob=WhileAway.AFTERIMAGE.get().create(l);
        h.assertTrue(mob!=null,"registered");
        h.assertTrue(mob.getAttributeValue(Attributes.MAX_HEALTH)==22,"health");
        h.assertTrue(mob.getAttributeValue(Attributes.ATTACK_DAMAGE)==4,"attack");
        h.assertTrue(!mob.canBeLeashed()&&!mob.isPushable(),"no pushing/leash");
        var p=h.absolutePos(new BlockPos(2,2,2));
        mob.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);mob.tick();
        h.assertTrue(mob.isRemoved(),"unbound removed");h.succeed();
    }
    @GameTest(template="empty") public static void afterimageGroundRefusesObstruction(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
        l.setBlock(p.below(),Blocks.STONE.defaultBlockState(),3);
        l.setBlock(p,Blocks.AIR.defaultBlockState(),3);l.setBlock(p.above(),Blocks.AIR.defaultBlockState(),3);
        l.setBlock(p.above(2),Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!AfterimageEvents.ground(l,p),"tall headroom blocked");
        h.assertTrue(l.getBlockState(p.above(2)).is(Blocks.BRICKS),"block retained");
        var far=p.offset(1000000,0,1000000);
        h.assertTrue(!AfterimageEvents.ground(l,far)&&!ListenerEvents.loaded(l,far),"no remote chunk requested");
        h.succeed();
    }
}
