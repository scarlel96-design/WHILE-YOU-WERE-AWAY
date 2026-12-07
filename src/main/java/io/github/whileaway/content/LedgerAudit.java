package io.github.whileaway.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Optional comparison of two independent ledgers. No campaign authority. */
public final class LedgerAudit {
    private static final String KEY="whileawayLedgerAudit";
    public static final int POST=1, HOLD=2;
    public record Pair(PostObservation.Site post,LostPropertyObservation.Site depot){}
    private LedgerAudit(){}
    public static Pair pair(ItemStack book){
        var post=PostNotebook.completed(book);
        var depot=LostPropertyNotebook.completed(book);
        if(post==null||depot==null||post.origin().equals(depot.origin()))return null;
        return new Pair(post,depot);
    }
    private static CompoundTag entry(ItemStack book){
        return book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    private static boolean matches(CompoundTag t,Pair pair){
        return pair!=null&&t.contains("Post",Tag.TAG_LONG)&&t.contains("PostTurn",Tag.TAG_INT)
                &&t.contains("Depot",Tag.TAG_LONG)&&t.contains("DepotTurn",Tag.TAG_INT)
                &&t.contains("Checks",Tag.TAG_INT)&&t.getInt("Checks")>=1&&t.getInt("Checks")<=3
                &&t.getLong("Post")==pair.post().origin().asLong()&&t.getInt("PostTurn")==pair.post().turns()
                &&t.getLong("Depot")==pair.depot().origin().asLong()&&t.getInt("DepotTurn")==pair.depot().turns();
    }
    public static int checks(ItemStack book){
        var t=entry(book);return matches(t,pair(book))?t.getInt("Checks"):0;
    }
    /** Invalidate a recheck when a source notebook changes. */
    public static void invalidate(ItemStack book){
        if(!book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().contains(KEY))return;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->tag.remove(KEY));
    }
    public static boolean recheck(ItemStack book,Pair expected,int check){
        if(expected==null||!expected.equals(pair(book))||(check!=POST&&check!=HOLD))return false;
        int before=checks(book),after=before|check;
        if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var t=new CompoundTag();
            t.putLong("Post",expected.post().origin().asLong());t.putInt("PostTurn",expected.post().turns());
            t.putLong("Depot",expected.depot().origin().asLong());t.putInt("DepotTurn",expected.depot().turns());
            t.putInt("Checks",after);tag.put(KEY,t);
        });
        return true;
    }
    public static void summary(ServerPlayer p,ItemStack book){
        if(pair(book)==null)return;
        p.displayClientMessage(Component.translatable("story.whileaway.ledger.counts"),false);
        int checks=checks(book);
        if(checks==3){
            p.displayClientMessage(Component.translatable("story.whileaway.ledger.limit"),false);
        }else{
            if((checks&POST)==0)p.displayClientMessage(Component.translatable("story.whileaway.ledger.post_hint"),false);
            if((checks&HOLD)==0)p.displayClientMessage(Component.translatable("story.whileaway.ledger.hold_hint"),false);
        }
    }
    /** Explicit sneak-use rechecks the two original signs, never a remote or altered sign. */
    public static boolean read(ServerPlayer p,ItemStack book,BlockPos pos){
        if(!p.isAlive()||p.isSpectator()||!p.isShiftKeyDown())return false;
        var pair=pair(book);if(pair==null)return false;
        int check;
        if(pos.equals(pair.post().second())&&pair.post().equals(PostObservation.locate(p.serverLevel(),pos)))check=POST;
        else if(pos.equals(pair.depot().third())&&pair.depot().equals(LostPropertyObservation.locate(p.serverLevel(),pos)))check=HOLD;
        else return false;
        boolean changed=recheck(book,pair,check);
        p.displayClientMessage(Component.translatable(changed?
                (check==POST?"story.whileaway.ledger.post_check":"story.whileaway.ledger.hold_check"):
                "story.whileaway.ledger.repeat"),false);
        if(checks(book)==3)p.displayClientMessage(Component.translatable("story.whileaway.ledger.limit"),false);
        return true;
    }
}
