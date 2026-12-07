package io.github.whileaway;

import io.github.whileaway.content.FishingEchoSpace;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.content.SiltjawSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class SiltjawGameTests {
    @GameTest(template="empty") public static void siltjawUnboundRemoval(GameTestHelper h){
        var l=h.getLevel();var m=WhileAway.SILTJAW.get().create(l);
        h.assertTrue(m!=null&&m.getAttributeValue(Attributes.MAX_HEALTH)==16&&m.getAttributeValue(Attributes.ATTACK_DAMAGE)==3,"registered attributes");
        h.assertTrue(m.canBreatheUnderwater()&&!m.isPushedByFluid()&&!m.isPushable()&&!m.canBeLeashed(),"water and push contract");
        var p=h.absolutePos(new BlockPos(4,2,4));m.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);m.tick();
        h.assertTrue(m.isRemoved(),"unbound removed");h.succeed();
    }
    @GameTest(template="empty") public static void siltjawTrackGeometry(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(8,3,8));var line=new FishingEchoSpace.Line(o,1);
        for(int a=-5;a<=5;a++)for(int f=-2;f<=2;f++){
            var p=HorizonGeometry.at(o,1,a,0,f);
            l.setBlock(p.below(),Blocks.WATER.defaultBlockState(),3);
            l.setBlock(p,Blocks.WATER.defaultBlockState(),3);l.setBlock(p.above(),Blocks.AIR.defaultBlockState(),3);
        }
        h.assertTrue(SiltjawSpace.clear(l,line,q->true),"open source strip");
        h.assertTrue(Math.abs(SiltjawSpace.project(line,SiltjawSpace.at(line,2.4))-2.4)<.000001,"rotation");
        var p=HorizonGeometry.at(o,1,4,0,1);
        h.assertTrue(!SiltjawSpace.clear(l,line,q->!q.equals(p.below())),"unloaded refused");
        l.setBlock(p,Blocks.BRICKS.defaultBlockState(),3);
        h.assertTrue(!SiltjawSpace.clear(l,line,q->true)&&l.getBlockState(p).is(Blocks.BRICKS),"obstruction retained");h.succeed();
    }
}
