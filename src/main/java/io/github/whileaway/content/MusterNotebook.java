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

/** Separate E2 entry/exit records and live threshold checks. No resident identity or historical date inferred. */
public final class MusterNotebook {
    private static final String KEY="whileawayMusterPoint";
    private MusterNotebook(){}
    private static CompoundTag entry(ItemStack b){return b.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);}
    public static int flags(ItemStack b,MusterObservation.Site s){
        var t=entry(b);int n=t.getInt("Flags");
        return b.is(WhileAway.RAIL_SURVEY_KIT.get())&&s!=null&&s.turns()>=0&&s.turns()<4
                &&t.contains("Origin",Tag.TAG_LONG)&&t.getLong("Origin")==s.origin().asLong()
                &&t.contains("Rotation",Tag.TAG_INT)&&t.getInt("Rotation")==s.turns()
                &&t.contains("Flags",Tag.TAG_INT)&&n>=1&&n<=7?n:0;
    }
    public static boolean record(ItemStack b,MusterObservation.Site s,int fact){
        if(!b.is(WhileAway.RAIL_SURVEY_KIT.get())||s==null||s.turns()<0||s.turns()>3||(fact!=1&&fact!=2&&fact!=4))return false;
        int before=flags(b,s),after=before|fact;if(before==after)return false;
        EvacuationAudit.invalidate(b);
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=new CompoundTag();t.putLong("Origin",s.origin().asLong());t.putInt("Rotation",s.turns());t.putInt("Flags",after);tag.put(KEY,t);
        });return true;
    }
    public static int checks(ItemStack b,MusterObservation.Site s){
        if(flags(b,s)!=7)return 0;
        var t=entry(b);int n=t.getInt("Checks");
        return t.contains("Checks",Tag.TAG_INT)&&n>=1&&n<=3?n:0;
    }
    public static boolean recheck(ServerLevel l,ItemStack b,MusterObservation.Site s,int side){
        if(flags(b,s)!=7||(side!=1&&side!=2)||!MusterObservation.intact(l,s)||!MusterObservation.markers(l,s))return false;
        int before=checks(b,s),after=before|side;if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=tag.getCompound(KEY);t.putInt("Checks",after);tag.put(KEY,t);
        });return true;
    }
    public static MusterObservation.Site completed(ItemStack b){
        var t=entry(b);if(!t.contains("Origin",Tag.TAG_LONG)||!t.contains("Rotation",Tag.TAG_INT))return null;
        var s=new MusterObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        return checks(b,s)==3?s:null;
    }
    public static boolean hasIndependentKitchen(ItemStack b){
        var m=completed(b);var k=KitchenNotebook.completedSite(b);
        return m!=null&&k!=null&&!m.origin().equals(k.origin());
    }
    public static boolean mayEcho(ItemStack b,MusterObservation.Site s){
        return checks(b,s)==3&&!entry(b).contains("RouteEcho");
    }
    public static boolean echoed(ItemStack b,MusterObservation.Site s){
        var t=entry(b);
        return checks(b,s)==3&&t.contains("RouteEcho",Tag.TAG_BYTE)&&t.getByte("RouteEcho")==1;
    }
    public static boolean recordEcho(ServerLevel l,ItemStack b,MusterObservation.Site s){
        if(!mayEcho(b,s)||!MusterObservation.intact(l,s)||!MusterObservation.markers(l,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=tag.getCompound(KEY);t.putBoolean("RouteEcho",true);tag.put(KEY,t);
        });return true;
    }
    public static void summary(ServerPlayer p,ItemStack b){
        var t=entry(b);if(!t.contains("Origin",Tag.TAG_LONG)||!t.contains("Rotation",Tag.TAG_INT))return;
        var s=new MusterObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));int n=flags(b,s);if(n==0)return;
        if((n&1)!=0)p.displayClientMessage(Component.translatable("story.whileaway.muster.fact0"),false);
        if((n&2)!=0)p.displayClientMessage(Component.translatable("story.whileaway.muster.fact1"),false);
        if((n&4)!=0)p.displayClientMessage(Component.translatable("story.whileaway.muster.fact2"),false);
        int checks=checks(b,s);
        p.displayClientMessage(Component.translatable(n!=7?"story.whileaway.muster.more":checks==3?"story.whileaway.muster.limit":"story.whileaway.muster.hint"),false);
        if(hasIndependentKitchen(b))p.displayClientMessage(Component.translatable("story.whileaway.muster.kitchen_compare"),false);
        if(echoed(b,s))p.displayClientMessage(Component.translatable("story.whileaway.muster_echo.record"),false);
        else if(mayEcho(b,s))p.displayClientMessage(Component.translatable("story.whileaway.muster_echo.hint"),false);
    }
    public static boolean read(ServerPlayer p,ItemStack b,BlockPos pos){
        if(!p.isAlive()||p.isSpectator())return false;
        var l=p.serverLevel();var s=MusterObservation.locate(l,pos);if(s==null)return false;
        int fact=MusterObservation.fact(s,pos);
        if(fact!=0)record(b,s,fact);
        else if(pos.equals(s.entry())&&p.isShiftKeyDown()&&mayEcho(b,s)){
            if(!io.github.whileaway.MusterEchoEvents.offer(p,b,s))
                p.displayClientMessage(Component.translatable("story.whileaway.muster_echo.unavailable"),false);
            return true;
        }else recheck(l,b,s,pos.equals(s.entry())?1:2);
        summary(p,b);return true;
    }
}
