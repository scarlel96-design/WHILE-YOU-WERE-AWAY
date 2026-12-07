package io.github.whileaway.entity;

import io.github.whileaway.HallEchoEvents;
import io.github.whileaway.WhileAway;
import io.github.whileaway.core.FoldedFigureLogic.Cue;
import io.github.whileaway.core.FoldedFigureLogic.Phase;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class FoldedFigureIntegrationGameTests {
    private record Fixture(BlockPos origin,HallEchoEvents.Site site,FoldedFigure figure,Player player) {}

    private static Fixture setup(GameTestHelper h){
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(1,1,1));
        var template=level.getStructureManager().get(WhileAway.id("repeated_waiting_hall")).orElseThrow();
        h.assertTrue(template.placeInWorld(level,origin,origin,new StructurePlaceSettings(),
                level.getRandom(),Block.UPDATE_ALL),"real hall placed");
        var site=new HallEchoEvents.Site(origin.offset(7,0,9),true);
        var figure=WhileAway.FOLDED_FIGURE.get().create(level);
        h.assertTrue(figure!=null,"figure created");
        var player=h.makeMockPlayer(GameType.SURVIVAL);
        player.setHealth(20);
        move(player,origin.offset(8,1,7));
        var start=origin.offset(7,1,7);
        figure.moveTo(start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
        figure.bind(player.getUUID(),site);
        return new Fixture(origin,site,figure,player);
    }

    private static void move(Player player,BlockPos p){
        player.setPos(p.getX()+.5,p.getY(),p.getZ()+.5);
    }

    private static void cleanup(Fixture f){
        f.figure().endVisit();
        f.player().discard();
    }

    @GameTest(template="empty")
    public static void boundFigureRequestsDamageOnlyAfterFullWarningAndWindup(GameTestHelper h){
        var f=setup(h);
        try{
            var cues=new ArrayList<Cue>();
            for(int age=1;age<62;age++){
                f.figure().advanceEncounter(f.player(),age,cues::add);
                h.assertTrue(f.player().getHealth()==20,"no premature damage at "+age);
            }
            h.assertTrue(f.figure().phase()==Phase.WINDUP,"attack preparation reached");
            h.assertTrue(cues.equals(List.of(Cue.WARN,Cue.WINDUP)),"two ordered warning cues");
            h.assertTrue(f.figure().advanceEncounter(f.player(),62,cues::add)==Cue.HIT,"attack cue");
            h.assertTrue(f.player().getHealth()<20,"actual mob damage applied to mock player");
            h.assertTrue(f.figure().isRemoved(),"figure ends after attack");
            float health=f.player().getHealth();
            f.figure().advanceEncounter(f.player(),63,cues::add);
            h.assertTrue(f.player().getHealth()==health,"no second damage");
        }finally{cleanup(f);}
        h.succeed();
    }

    @GameTest(template="empty")
    public static void boundFigureRetreatAndGeometryLossPreventAttack(GameTestHelper h){
        var f=setup(h);
        try{
            var cues=new ArrayList<Cue>();
            h.assertTrue(f.figure().advanceEncounter(f.player(),1,cues::add)==Cue.WARN,"warning first");
            move(f.player(),f.origin().offset(3,1,7));
            h.assertTrue(f.figure().advanceEncounter(f.player(),2,cues::add)==Cue.END,"retreat ends threat");
            h.assertTrue(f.figure().isRemoved() && f.player().getHealth()==20,"retreat unharmed");
        }finally{cleanup(f);}
        h.succeed();
    }

    @GameTest(template="empty")
    public static void boundFigureRejectsForeignWitnessAndCannotBeSaved(GameTestHelper h){
        var f=setup(h);
        var stranger=h.makeMockPlayer(GameType.SURVIVAL);
        try{
            stranger.setUUID(UUID.randomUUID());
            move(stranger,f.origin().offset(8,1,7));
            h.assertTrue(!f.figure().save(new CompoundTag()),"temporary entity cannot be serialized");
            long now=h.getLevel().getGameTime();
            h.assertTrue(!f.figure().expiredAt(now+99),"before absolute expiry");
            h.assertTrue(f.figure().expiredAt(now+100),"expired after skipped world time");
            h.assertTrue(f.figure().expiredAt(now-1),"clock rollback rejected");
            h.assertTrue(f.figure().advanceEncounter(stranger,1,cue->{})==Cue.END,"foreign witness rejected");
            h.assertTrue(f.figure().isRemoved(),"foreign witness cannot inherit encounter");
        }finally{stranger.discard();cleanup(f);}
        h.succeed();
    }

    @GameTest(template="empty")
    public static void boundFigureRejectsPathOutsideCentralCorridor(GameTestHelper h){
        var f=setup(h);
        try{
            var a=f.origin().offset(7,1,7);
            var b=f.origin().offset(8,1,7);
            var aisle=f.origin().offset(3,1,7);
            var n1=new Node(a.getX(),a.getY(),a.getZ());
            var n2=new Node(b.getX(),b.getY(),b.getZ());
            var n3=new Node(aisle.getX(),aisle.getY(),aisle.getZ());
            h.assertTrue(f.figure().pathAllowed(new Path(List.of(n1,n2),b,true)),"central path admitted");
            h.assertTrue(!f.figure().pathAllowed(new Path(List.of(n1,n3,n2),b,true)),"aisle path rejected");
            h.assertTrue(!f.figure().pathAllowed(new Path(List.of(n1,n2),b,false)),"incomplete path rejected");
            var border=f.origin().offset(4,0,7);
            h.getLevel().setBlock(border,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
            h.assertTrue(f.figure().advanceEncounter(f.player(),1,cue->{})==Cue.END,"modified perimeter rejected");
            h.assertTrue(h.getLevel().getBlockState(border).is(Blocks.BRICKS),"fixture preserved");
        }finally{cleanup(f);}
        h.succeed();
    }
}
