package io.github.whileaway;

import io.github.whileaway.content.WoodlandTrace;
import io.github.whileaway.content.PostNotebook;
import io.github.whileaway.content.PostObservation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class WoodlandTraceGameTests {
    @GameTest(template="empty")
    public static void traceMethodsAreIndependentAndTyped(GameTestHelper h){
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        var site=new PostObservation.Site(h.absolutePos(BlockPos.ZERO),0);
        PostNotebook.record(book,site,1);PostNotebook.record(book,site,2);
        h.assertTrue(!WoodlandTrace.remember(book,0)&&!WoodlandTrace.remember(book,4),"invalid methods");
        h.assertTrue(!WoodlandTrace.remember(new ItemStack(Items.BOOK),1),"wrong item");
        h.assertTrue(WoodlandTrace.remember(book,1)&&!WoodlandTrace.remember(book,1),"one quiet record");
        h.assertTrue(WoodlandTrace.remember(book,2)&&WoodlandTrace.methods(book.copy())==3,"independent evidence");
        h.assertTrue(!WoodlandTrace.remember(book,3)&&PostNotebook.completed(book).equals(site),"no replay or unrelated mutation");
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound("whileawayWoodlandTrace");t.putString("Methods","3");tag.put("whileawayWoodlandTrace",t);
        });
        h.assertTrue(WoodlandTrace.methods(book)==0,"malformed record ignored");
        h.assertTrue(WoodlandTrace.within(1200,0,144)&&!WoodlandTrace.within(1201,0,144)
                &&!WoodlandTrace.within(1200,0,145)&&!WoodlandTrace.within(0,1,0),"bounded collection");
        h.succeed();
    }
}
