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
public final class KitchenGameTests {
    @GameTest(template="empty")
    public static void rotatedKitchenRecordsRequireRealFurniture(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(18,1,2));
        var template=l.getStructureManager().get(WhileAway.id("communal_kitchen")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"kitchen placed");
        var box=new BoundingBox(o.getX()-14,o.getY(),o.getZ(),o.getX(),o.getY()+8,o.getZ()+14);
        var s=KitchenObservation.inspect(l,box);
        h.assertTrue(s!=null&&s.turns()==1,"rotated kitchen recognized");
        var b=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var post=new PostObservation.Site(o.offset(128,0,0),0);
        PostNotebook.record(b,post,1);PostNotebook.record(b,post,2);
        h.assertTrue(!KitchenNotebook.record(new ItemStack(Items.BOOK),s,1)&&!KitchenNotebook.record(b,s,7),"invalid input");
        KitchenNotebook.record(b,s,4);KitchenNotebook.record(b,s,1);
        h.assertTrue(!KitchenNotebook.compare(l,b,s),"all three records required");
        KitchenNotebook.record(b,s,2);
        var seat=s.at(2,1,8);var original=l.getBlockState(seat);
        l.setBlock(seat,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!KitchenNotebook.compare(l,b,s)&&l.getBlockState(seat).is(Blocks.BRICKS),"player change preserved");
        l.setBlock(seat,original,Block.UPDATE_ALL);
        h.assertTrue(KitchenNotebook.compare(l,b,s)&&KitchenNotebook.compared(b.copy(),s),"source-bound result");
        h.assertTrue(!KitchenNotebook.compare(l,b,s)&&!KitchenNotebook.record(b,s,2),"no replay");
        h.assertTrue(KitchenNotebook.mayEcho(b,s)&&SupperEchoSpace.clear(l,s,p->true),"clear setting volume");
        var table=s.at(3,2,8);
        h.assertTrue(!SupperEchoSpace.clear(l,s,p->!p.equals(table.above())),"unloaded presentation refused");
        l.setBlock(table.above(),Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!KitchenNotebook.recordEcho(l,b,s)&&l.getBlockState(table.above()).is(Blocks.BRICKS),"obstruction preserved");
        l.setBlock(table.above(),Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(KitchenNotebook.recordEcho(l,b,s)&&KitchenNotebook.echoed(b.copy(),s),"typed echo receipt");
        h.assertTrue(!KitchenNotebook.recordEcho(l,b,s)&&KitchenNotebook.compared(b,s),"no replay or comparison loss");
        // Synthetic remote E-02 receipt. Only the local kitchen is physically tested here.
        var m=new MusterObservation.Site(o.offset(128,0,0),0);
        MusterNotebook.record(b,m,1);MusterNotebook.record(b,m,2);MusterNotebook.record(b,m,4);
        CustomData.update(DataComponents.CUSTOM_DATA,b,t->{var e=t.getCompound("whileawayMusterPoint");e.putInt("Checks",3);t.put("whileawayMusterPoint",e);});
        var pair=EvacuationAudit.pair(b);
        h.assertTrue(pair!=null&&!EvacuationAudit.recheck(l,b,pair,EvacuationAudit.MEAL,s.second()),"wrong meal sign");
        l.setBlock(seat,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!EvacuationAudit.recheck(l,b,pair,EvacuationAudit.MEAL,s.third()),"changed furniture refused");
        l.setBlock(seat,original,Block.UPDATE_ALL);
        h.assertTrue(EvacuationAudit.recheck(l,b,pair,EvacuationAudit.MEAL,s.third())&&EvacuationAudit.checks(b.copy())==1,"real meal recheck");
        h.assertTrue(!EvacuationAudit.recheck(l,b,pair,EvacuationAudit.MEAL,s.third()),"no duplicate");
        // Simulate the second receipt for serialization tests, not physical route evidence.
        CustomData.update(DataComponents.CUSTOM_DATA,b,t->{var e=t.getCompound("whileawayEvacuationAudit");e.putInt("Checks",3);t.put("whileawayEvacuationAudit",e);});
        h.assertTrue(EvacuationAudit.checks(b.copy())==3,"both typed receipts");
        CustomData.update(DataComponents.CUSTOM_DATA,b,t->{var e=t.getCompound("whileawayEvacuationAudit");e.putString("Checks","3");t.put("whileawayEvacuationAudit",e);});
        h.assertTrue(EvacuationAudit.checks(b)==0,"bad audit type");
        KitchenNotebook.record(b,new KitchenObservation.Site(o.offset(256,0,0),0),1);
        h.assertTrue(!b.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().contains("whileawayEvacuationAudit")&&MusterNotebook.completed(b).equals(m),"meal replacement clears audit but retains route");
        h.assertTrue(!KitchenNotebook.compared(b,s)&&!KitchenNotebook.echoed(b,s)&&PostNotebook.completed(b).equals(post),"source reset retains other notes");
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=tag.getCompound("whileawayCommunalKitchen");t.putString("Flags","7");tag.put("whileawayCommunalKitchen",t);
        });
        h.assertTrue(KitchenNotebook.flags(b,new KitchenObservation.Site(o.offset(256,0,0),0))==0,"malformed mask rejected");
        h.succeed();
    }
}
