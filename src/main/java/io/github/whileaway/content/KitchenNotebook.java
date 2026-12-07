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

/** K-04 meal records. Never changes food, containers, furniture or story progress. */
public final class KitchenNotebook {
    private static final String KEY="whileawayCommunalKitchen";
    private KitchenNotebook(){}
    private static CompoundTag entry(ItemStack b){return b.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);}
    private static boolean valid(CompoundTag t){
        return t.contains("Origin",Tag.TAG_LONG)&&t.contains("Rotation",Tag.TAG_INT)&&t.contains("Flags",Tag.TAG_INT)
                &&t.getInt("Rotation")>=0&&t.getInt("Rotation")<4&&t.getInt("Flags")>=1&&t.getInt("Flags")<=7;
    }
    public static int flags(ItemStack b,KitchenObservation.Site s){
        var t=entry(b);
        return b.is(WhileAway.RAIL_SURVEY_KIT.get())&&s!=null&&valid(t)&&t.getLong("Origin")==s.origin().asLong()
                &&t.getInt("Rotation")==s.turns()?t.getInt("Flags"):0;
    }
    public static boolean record(ItemStack b,KitchenObservation.Site s,int fact){
        if(!b.is(WhileAway.RAIL_SURVEY_KIT.get())||s==null||s.turns()<0||s.turns()>3||(fact!=1&&fact!=2&&fact!=4))return false;
        int before=flags(b,s),after=before|fact;
        if(before==after)return false;
        EvacuationAudit.invalidate(b);
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=new CompoundTag();t.putLong("Origin",s.origin().asLong());t.putInt("Rotation",s.turns());
            t.putInt("Flags",after);tag.put(KEY,t);
        });return true;
    }
    public static boolean compared(ItemStack b,KitchenObservation.Site s){
        var t=entry(b);return flags(b,s)==7&&t.contains("Compared",Tag.TAG_BYTE)&&t.getByte("Compared")==1;
    }
    public static boolean compare(ServerLevel l,ItemStack b,KitchenObservation.Site s){
        if(flags(b,s)!=7||compared(b,s)||!KitchenObservation.intact(l,s)||!KitchenObservation.furniture(l,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=tag.getCompound(KEY);t.putBoolean("Compared",true);tag.put(KEY,t);
        });return true;
    }
    public static KitchenObservation.Site completedSite(ItemStack b){
        var t=entry(b);if(!valid(t))return null;
        var s=new KitchenObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        return compared(b,s)?s:null;
    }
    public static boolean mayEcho(ItemStack b,KitchenObservation.Site s){
        return compared(b,s)&&!entry(b).contains("SupperEcho");
    }
    public static boolean echoed(ItemStack b,KitchenObservation.Site s){
        var t=entry(b);return compared(b,s)&&t.contains("SupperEcho",Tag.TAG_BYTE)&&t.getByte("SupperEcho")==1;
    }
    public static boolean recordEcho(ServerLevel l,ItemStack b,KitchenObservation.Site s){
        if(!mayEcho(b,s)||!KitchenObservation.intact(l,s)||!KitchenObservation.furniture(l,s)
                ||!SupperEchoSpace.clear(l,s,q->l.getChunkSource().getChunkNow(q.getX()>>4,q.getZ()>>4)!=null))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,b,tag->{
            var t=tag.getCompound(KEY);t.putBoolean("SupperEcho",true);tag.put(KEY,t);
        });return true;
    }
    public static void summary(ServerPlayer p,ItemStack b){
        var t=entry(b);if(!valid(t))return;
        var s=new KitchenObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        int flags=flags(b,s);if(flags==0)return;
        if((flags&1)!=0)p.displayClientMessage(Component.translatable("story.whileaway.kitchen.breakfast"),false);
        if((flags&2)!=0)p.displayClientMessage(Component.translatable("story.whileaway.kitchen.prepared"),false);
        if((flags&4)!=0)p.displayClientMessage(Component.translatable("story.whileaway.kitchen.issued"),false);
        p.displayClientMessage(Component.translatable(flags!=7?"story.whileaway.kitchen.more":
                compared(b,s)?"story.whileaway.kitchen.limit":"story.whileaway.kitchen.hint"),false);
        if(echoed(b,s))p.displayClientMessage(Component.translatable("story.whileaway.supper.record"),false);
        else if(mayEcho(b,s))p.displayClientMessage(Component.translatable("story.whileaway.supper.hint"),false);
    }
    public static boolean read(ServerPlayer p,ItemStack b,BlockPos pos){
        if(!p.isAlive()||p.isSpectator())return false;
        var l=p.serverLevel();var s=KitchenObservation.locate(l,pos);if(s==null)return false;
        int fact=KitchenObservation.fact(s,pos);
        if(fact!=0){record(b,s,fact);summary(p,b);return true;}
        if(p.isShiftKeyDown()&&mayEcho(b,s)){
            if(!io.github.whileaway.SupperEchoEvents.offer(p,b,s))
                p.displayClientMessage(Component.translatable("story.whileaway.supper.unavailable"),false);
            return true;
        }
        if(!compared(b,s)&&!compare(l,b,s)&&flags(b,s)==7)
            p.displayClientMessage(Component.translatable("story.whileaway.kitchen.changed"),false);
        else summary(p,b);
        return true;
    }
}
