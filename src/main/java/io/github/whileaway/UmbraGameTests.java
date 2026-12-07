package io.github.whileaway;

import io.github.whileaway.entity.Umbra;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class UmbraGameTests {
    @GameTest(template="empty")
    public static void umbraAttributesAndUnboundRemoval(GameTestHelper h){
        var l=h.getLevel();Umbra mob=WhileAway.UMBRA.get().create(l);
        h.assertTrue(mob!=null,"registered");
        h.assertTrue(mob.getAttributeValue(Attributes.MAX_HEALTH)==20,"health");
        h.assertTrue(mob.getAttributeValue(Attributes.ATTACK_DAMAGE)==4,"attack");
        h.assertTrue(!mob.isPushable()&&!mob.canBeLeashed(),"no shove or leash");
        h.assertTrue(mob.warningPose(),"initial pose");
        var p=h.absolutePos(new BlockPos(2,2,2));
        mob.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);mob.tick();
        h.assertTrue(mob.isRemoved(),"unbound entity removed");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void umbraRejectsSurfaceAndUnloadedPositions(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,2,2));
        l.setBlock(p.below(),Blocks.STONE.defaultBlockState(),3);
        l.setBlock(p,Blocks.AIR.defaultBlockState(),3);
        l.setBlock(p.above(),Blocks.AIR.defaultBlockState(),3);
        var surface=new BlockPos(p.getX(),l.getMaxBuildHeight()-4,p.getZ());
        h.assertTrue(!UmbraEvents.safeGround(l,surface),"surface rejected");
        var distant=p.offset(1000000,0,1000000);
        h.assertTrue(!UmbraEvents.loaded(l,distant),"distant chunk not loaded");
        h.assertTrue(UmbraEvents.light(l,distant)==15,"missing light fails closed");
        h.assertTrue(!UmbraEvents.safeGround(l,distant),"unloaded ground rejected");
        h.assertTrue(!UmbraEvents.loaded(l,distant),"no chunk requested");
        h.succeed();
    }
}
