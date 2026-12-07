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

    @GameTest(template="empty")
    public static void figurePlacementRejectsBlockedCandidatesAndRemovesMissingOwner(GameTestHelper h){
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(1,1,1));
        var template=level.getStructureManager().get(WhileAway.id("repeated_waiting_hall")).orElseThrow();
        h.assertTrue(template.placeInWorld(level,origin,origin,
                new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),
                level.getRandom(),net.minecraft.world.level.block.Block.UPDATE_ALL),"real hall placed");
        var site=new HallEchoEvents.Site(origin.offset(7,0,9),true);
        var player=h.makeMockPlayer(GameType.SURVIVAL);
        var pos=origin.offset(2,1,9);
        player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        var a=origin.offset(7,1,6);
        var b=origin.offset(7,1,12);
        var stone=net.minecraft.world.level.block.Blocks.BRICKS.defaultBlockState();
        level.setBlock(a,stone,3);
        level.setBlock(b,stone,3);
        try{
            h.assertTrue(HallEchoEvents.spawnFigure(player,site)==null,"both blocked positions rejected");
            h.assertTrue(level.getBlockState(a).is(net.minecraft.world.level.block.Blocks.BRICKS),
                    "existing obstruction not removed");
            level.setBlock(a,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
            var figure=HallEchoEvents.spawnFigure(player,site);
            h.assertTrue(figure!=null,"clear candidate spawns actual entity");
            try{
                h.assertTrue(figure.bound() && figure.blockPosition().equals(a),"bound entity at clear candidate");
                h.assertTrue(level.getEntity(figure.getUUID())==figure,"server registered actual entity");
                figure.tick();
                h.assertTrue(figure.isRemoved(),"no connected owner: entity removed");
            }finally{figure.endVisit();}
        }finally{player.discard();}
        h.succeed();
    }
}
