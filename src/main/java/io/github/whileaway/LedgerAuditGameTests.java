package io.github.whileaway;

import io.github.whileaway.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class LedgerAuditGameTests {
    private static void postal(ItemStack book,PostObservation.Site s){
        PostNotebook.record(book,s,1);PostNotebook.record(book,s,2);
    }
    private static void depot(ItemStack book,LostPropertyObservation.Site s){
        LostPropertyNotebook.record(book,s,1);LostPropertyNotebook.record(book,s,2);LostPropertyNotebook.record(book,s,4);
    }
    @GameTest(template="empty")
    public static void independentLedgerPairAndRechecks(GameTestHelper h){
        var o=h.absolutePos(BlockPos.ZERO);
        var post=new PostObservation.Site(o,1);
        var lost=new LostPropertyObservation.Site(o.offset(128,0,0),2);
        var book=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        postal(book,post);
        h.assertTrue(LedgerAudit.pair(book)==null&&!LedgerAudit.recheck(book,null,LedgerAudit.POST),"one ledger insufficient");
        depot(book,new LostPropertyObservation.Site(o,0));
        h.assertTrue(LedgerAudit.pair(book)==null,"same origin refused");
        depot(book,lost);
        var pair=LedgerAudit.pair(book);
        h.assertTrue(pair!=null&&LedgerAudit.checks(book)==0,"independent ledgers ready without completed encounters");
        h.assertTrue(!LedgerAudit.recheck(book,pair,3),"combined input refused");
        h.assertTrue(LedgerAudit.recheck(book,pair,LedgerAudit.HOLD)&&LedgerAudit.checks(book)==2,"either order");
        h.assertTrue(!LedgerAudit.recheck(book,pair,LedgerAudit.HOLD),"duplicate refused");
        h.assertTrue(LedgerAudit.recheck(book,pair,LedgerAudit.POST)&&LedgerAudit.checks(book.copy())==3,"two rechecks survive copy");
        var before=book.get(DataComponents.CUSTOM_DATA);
        h.assertTrue(pair.equals(LedgerAudit.pair(book))&&LedgerAudit.checks(book)==3&&before.equals(book.get(DataComponents.CUSTOM_DATA)),"read only");
        h.assertTrue(PostNotebook.recordEcho(book,post)&&LostPropertyNotebook.recordWitness(book,lost),"encounters independent");
        h.assertTrue(LedgerAudit.checks(book)==3,"event completion does not invalidate rechecks");
        var other=new LostPropertyObservation.Site(o.offset(256,0,0),0);
        depot(book,other);
        h.assertTrue(LedgerAudit.checks(book)==0&&!LedgerAudit.recheck(book,pair,LedgerAudit.POST),"stale pair refused");
        depot(book,lost);
        h.assertTrue(LedgerAudit.checks(book)==0,"old checks do not revive");
        h.assertTrue(PostNotebook.echoed(book,post),"other source retained");
        h.assertTrue(LedgerAudit.recheck(book,LedgerAudit.pair(book),LedgerAudit.POST),"fresh recheck");
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound("whileawayLedgerAudit");t.putString("Checks","3");tag.put("whileawayLedgerAudit",t);
        });
        h.assertTrue(LedgerAudit.checks(book)==0,"malformed checks rejected");
        h.assertTrue(RailSurveyKit.surveyTypes().size()==14&&RailSurveyKit.surveyTypes().containsAll(java.util.List.of(
                "weather_station","post_sorting_office","lost_property_depot","waterworks","communal_kitchen","muster_point","transfer_station")),"new sites discoverable");
        h.succeed();
    }
}
