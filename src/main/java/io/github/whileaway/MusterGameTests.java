package io.github.whileaway;

import io.github.whileaway.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class MusterGameTests {
    @GameTest(template="empty")
    public static void rotatedMusterRouteChecksAndIndependentMealEvidence(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(18,1,2));
        var template=l.getStructureManager().get(WhileAway.id("muster_point")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"muster placed");
        var box=new BoundingBox(o.getX()-14,o.getY(),o.getZ(),o.getX(),o.getY()+7,o.getZ()+12);
        var s=MusterObservation.inspect(l,box);h.assertTrue(s!=null&&s.turns()==1,"rotated non-square route");
        var b=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        h.assertTrue(!MusterNotebook.record(new ItemStack(Items.BOOK),s,1)&&!MusterNotebook.record(b,s,7),"bad input");
        MusterNotebook.record(b,s,4);MusterNotebook.record(b,s,1);
        h.assertTrue(!MusterNotebook.recheck(l,b,s,1),"all records required");
        MusterNotebook.record(b,s,2);
        h.assertTrue(MusterNotebook.recheck(l,b,s,2)&&MusterNotebook.checks(b,s)==2,"either order");
        var marker=s.entry();l.setBlock(marker,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!MusterNotebook.recheck(l,b,s,1)&&l.getBlockState(marker).is(Blocks.BRICKS),"player marker change retained");
        l.setBlock(marker,Blocks.YELLOW_TERRACOTTA.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(MusterNotebook.recheck(l,b,s,1)&&MusterNotebook.completed(b.copy()).equals(s),"source-bound result");
        h.assertTrue(!MusterNotebook.recheck(l,b,s,1)&&!MusterNotebook.hasIndependentKitchen(b),"no duplicate or meal bypass");
        h.assertTrue(MusterNotebook.mayEcho(b,s)&&!MusterNotebook.echoed(b,s),"optional route echo");
        h.assertTrue(MusterEchoEvents.inRoom(s,s.at(6,1,7))&&!MusterEchoEvents.inRoom(s,s.at(6,1,15)),"rotated room bounds");
        l.setBlock(marker,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!MusterNotebook.recordEcho(l,b,s)&&l.getBlockState(marker).is(Blocks.BRICKS),"changed route prevents receipt");
        l.setBlock(marker,Blocks.YELLOW_TERRACOTTA.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(MusterNotebook.recordEcho(l,b,s)&&MusterNotebook.echoed(b.copy(),s)&&!MusterNotebook.recordEcho(l,b,s),"single source-bound echo receipt");
        // Synthetic remote meal receipt for this isolated structure fixture.
        var k=new KitchenObservation.Site(o.offset(128,0,0),0);
        KitchenNotebook.record(b,k,1);KitchenNotebook.record(b,k,2);KitchenNotebook.record(b,k,4);
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=tag.getCompound("whileawayCommunalKitchen");t.putBoolean("Compared",true);tag.put("whileawayCommunalKitchen",t);
        });
        h.assertTrue(MusterNotebook.hasIndependentKitchen(b),"independent records permit comparison");
        var pair=EvacuationAudit.pair(b);
        h.assertTrue(pair!=null&&EvacuationAudit.checks(b)==0,"two sources without rechecks");
        h.assertTrue(!EvacuationAudit.recheck(l,b,pair,EvacuationAudit.ROUTE,s.second()),"wrong sign");
        l.setBlock(marker,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!EvacuationAudit.recheck(l,b,pair,EvacuationAudit.ROUTE,s.third()),"changed route refused");
        l.setBlock(marker,Blocks.YELLOW_TERRACOTTA.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(EvacuationAudit.recheck(l,b,pair,EvacuationAudit.ROUTE,s.third())&&EvacuationAudit.checks(b.copy())==2,"real route recheck");
        h.assertTrue(!EvacuationAudit.recheck(l,b,pair,EvacuationAudit.ROUTE,s.third()),"no duplicate");
        MusterNotebook.record(b,new MusterObservation.Site(o.offset(256,0,0),0),1);
        h.assertTrue(MusterNotebook.completed(b)==null&&!MusterNotebook.echoed(b,s)&&!MusterNotebook.hasIndependentKitchen(b)&&KitchenNotebook.compared(b,k),"source replacement retains meal");
        h.assertTrue(EvacuationAudit.checks(b)==0&&!b.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().contains("whileawayEvacuationAudit"),"route replacement clears audit");
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=tag.getCompound("whileawayMusterPoint");t.putString("Flags","7");tag.put("whileawayMusterPoint",t);
        });
        h.assertTrue(MusterNotebook.completed(b)==null,"bad source");
        h.succeed();
    }
}
