package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Compare independent closure records. Never equate portions with admissions. */
public final class EvacuationAudit {
    private static final String KEY="whileawayEvacuationAudit";
    public static final int MEAL=1, ROUTE=2;
    public record Pair(KitchenObservation.Site kitchen,MusterObservation.Site muster){}
    private EvacuationAudit(){}
    public static Pair pair(ItemStack b){
        if(!b.is(WhileAway.RAIL_SURVEY_KIT.get()))return null;
        var k=KitchenNotebook.completedSite(b);
        var m=MusterNotebook.completed(b);
        return k==null||m==null||k.origin().equals(m.origin())?null:new Pair(k,m);
    }
    private static CompoundTag entry(ItemStack b){
        return b.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    public static int checks(ItemStack b){
        var p=pair(b);if(p==null)return 0;
        var t=entry(b);
        if(!t.contains("Kitchen",Tag.TAG_LONG)||!t.contains("KitchenTurn",Tag.TAG_INT)
                ||!t.contains("Muster",Tag.TAG_LONG)||!t.contains("MusterTurn",Tag.TAG_INT)
                ||!t.contains("Checks",Tag.TAG_INT))return 0;
        int n=t.getInt("Checks");
        return n>=1&&n<=3&&t.getLong("Kitchen")==p.kitchen().origin().asLong()
                &&t.getInt("KitchenTurn")==p.kitchen().turns()
                &&t.getLong("Muster")==p.muster().origin().asLong()
                &&t.getInt("MusterTurn")==p.muster().turns()?n:0;
    }
    public static void invalidate(ItemStack b){
        if(b.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().contains(KEY))
            CustomData.update(DataComponents.CUSTOM_DATA,b,t->t.remove(KEY));
    }
    /** Validate the local original geometry. Do not load the remote site. */
    public static boolean recheck(ServerLevel l,ItemStack b,Pair p,int check,BlockPos pos){
        if(p==null||!p.equals(pair(b)))return false;
        if(check==MEAL){
            if(!p.kitchen().third().equals(pos)||!KitchenObservation.intact(l,p.kitchen())
                    ||!KitchenObservation.furniture(l,p.kitchen()))return false;
        }else if(check==ROUTE){
            if(!p.muster().third().equals(pos)||!MusterObservation.intact(l,p.muster())
                    ||!MusterObservation.markers(l,p.muster()))return false;
        }else return false;
        int before=checks(b),after=before|check;if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=new CompoundTag();
            t.putLong("Kitchen",p.kitchen().origin().asLong());t.putInt("KitchenTurn",p.kitchen().turns());
            t.putLong("Muster",p.muster().origin().asLong());t.putInt("MusterTurn",p.muster().turns());
            t.putInt("Checks",after);tag.put(KEY,t);
        });return true;
    }
    public static void summary(ServerPlayer p,ItemStack b){
        if(pair(b)==null)return;
        int n=checks(b);
        if(n==3){
            p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.meal"),false);
            p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.route"),false);
            p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.limit"),false);
            p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.question"),false);
        }else{
            if((n&MEAL)==0)p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.meal_hint"),false);
            if((n&ROUTE)==0)p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.route_hint"),false);
        }
    }
    public static boolean read(ServerPlayer p,ItemStack b,BlockPos pos){
        if(!p.isAlive()||p.isSpectator()||!p.isShiftKeyDown())return false;
        var pair=pair(b);if(pair==null)return false;
        var l=p.serverLevel();int check;
        if(pos.equals(pair.kitchen().third())&&pair.kitchen().equals(KitchenObservation.locate(l,pos)))check=MEAL;
        else if(pos.equals(pair.muster().third())&&pair.muster().equals(MusterObservation.locate(l,pos)))check=ROUTE;
        else return false;
        boolean added=recheck(l,b,pair,check,pos);
        if(!added)p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.repeat"),false);
        else if(check==MEAL)p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.meal"),false);
        else p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.route"),false);
        if(checks(b)==3){
            p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.limit"),false);
            p.displayClientMessage(Component.translatable("story.whileaway.evac_audit.question"),false);
        }
        return true;
    }
}
