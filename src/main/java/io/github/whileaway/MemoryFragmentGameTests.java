package io.github.whileaway;

import io.github.whileaway.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class MemoryFragmentGameTests {
    private static void complete(ItemStack b,DispatchObservation.Site s){
        DispatchNotebook.record(b,s,1);DispatchNotebook.record(b,s,2);
        DispatchNotebook.compare(b,s,true);DispatchNotebook.completeEcho(b,s);
    }
    @GameTest(template="empty")
    public static void memoryEvidenceIsOptionalAndSourceBound(GameTestHelper h){
        var o=h.absolutePos(BlockPos.ZERO);
        var s=new DispatchObservation.Site(o,1);
        var other=new DispatchObservation.Site(o.offset(128,0,0),2);
        var b=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        h.assertTrue(!MemoryFragmentNotebook.record(b,s),"source required");
        complete(b,s);
        h.assertTrue(!HomeEchoNotebook.recorded(b)&&MemoryFragmentNotebook.record(b,s),"home not required");
        h.assertTrue(MemoryFragmentNotebook.recorded(b.copy(),s)&&!MemoryFragmentNotebook.record(b,s),"typed copy and idempotence");
        h.assertTrue(!MemoryFragmentNotebook.record(b,other)&&!MemoryFragmentNotebook.record(new ItemStack(Items.BOOK),s),"other source and wrong item");
        HomeEchoNotebook.remember(b);
        h.assertTrue(MemoryFragmentNotebook.recorded(b,s)&&HomeEchoNotebook.recorded(b),"independent evidence");
        complete(b,other);complete(b,s);
        h.assertTrue(!MemoryFragmentNotebook.recorded(b,s)&&HomeEchoNotebook.recorded(b),"source replacement clears old memory only");
        h.assertTrue(MemoryFragmentNotebook.record(b,s),"fresh evidence");
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=tag.getCompound("whileawayOpeningFragment");t.putString("Observed","true");tag.put("whileawayOpeningFragment",t);
        });
        h.assertTrue(!MemoryFragmentNotebook.recorded(b,s),"malformed flag rejected");
        h.succeed();
    }
}
