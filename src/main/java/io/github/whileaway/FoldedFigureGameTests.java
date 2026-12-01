package io.github.whileaway;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class FoldedFigureGameTests {
    @GameTest(template="empty")
    public static void unboundFigureCannotBecomeAnAutonomousAttacker(GameTestHelper h){
        var figure=WhileAway.FOLDED_FIGURE.get().create(h.getLevel());
        h.assertTrue(figure!=null,"registered figure created");
        h.assertTrue(!figure.bound(),"unbound by default");
        h.assertTrue(figure.getAttributeValue(Attributes.ATTACK_DAMAGE)==3,"initial attack attribute");
        var p=h.absolutePos(new BlockPos(2,2,2));
        figure.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);
        figure.tick();
        h.assertTrue(figure.isRemoved(),"unbound figure discards on server tick");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void pressureDamageAdapterUsesActualPlayerDamagePath(GameTestHelper h){
        var player=h.makeMockPlayer(GameType.SURVIVAL);
        player.setHealth(20);
        var p=h.absolutePos(new BlockPos(2,2,2));
        player.setPos(p.getX()+.5,p.getY(),p.getZ()+.5);
        h.assertTrue(HallEchoEvents.requestPressureDamage(player),"generic damage accepted");
        h.assertTrue(Math.abs(player.getHealth()-18)<.01,"unarmored mock player loses two HP");
        player.discard();
        h.succeed();
    }
}
