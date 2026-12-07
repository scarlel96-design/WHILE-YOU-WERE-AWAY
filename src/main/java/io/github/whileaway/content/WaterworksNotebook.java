package io.github.whileaway.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Optional site-local water-level reproduction. Never changes a vessel. */
public final class WaterworksNotebook {
    private static final String KEY="whileawayWaterworks";
    private WaterworksNotebook(){}
    private static CompoundTag entry(ItemStack book){
        return book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    private static boolean valid(CompoundTag t){
        return t.contains("Origin",Tag.TAG_LONG)&&t.contains("Rotation",Tag.TAG_INT)
                &&t.contains("Flags",Tag.TAG_INT)&&t.getInt("Rotation")>=0&&t.getInt("Rotation")<4
                &&t.getInt("Flags")>=1&&t.getInt("Flags")<=3;
    }
    public static int flags(ItemStack book,WaterworksObservation.Site s){
        var t=entry(book);
        return s!=null&&valid(t)&&t.getLong("Origin")==s.origin().asLong()
                &&t.getInt("Rotation")==s.turns()?t.getInt("Flags"):0;
    }
    public static boolean record(ItemStack book,WaterworksObservation.Site s,int fact){
        if(s==null||s.turns()<0||s.turns()>3||(fact!=1&&fact!=2))return false;
        int before=flags(book,s),after=before|fact;
        if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var t=new CompoundTag();t.putLong("Origin",s.origin().asLong());
            t.putInt("Rotation",s.turns());t.putInt("Flags",after);tag.put(KEY,t);
        });
        return true;
    }
    public static boolean reproduced(ItemStack book,WaterworksObservation.Site s){
        var t=entry(book);return flags(book,s)==3&&t.contains("Reproduced",Tag.TAG_BYTE)&&t.getByte("Reproduced")==1;
    }
    public static boolean reproduce(ServerLevel l,ItemStack book,WaterworksObservation.Site s){
        if(flags(book,s)!=3||entry(book).contains("Reproduced")||!WaterworksObservation.matches(l,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound(KEY);t.putBoolean("Reproduced",true);tag.put(KEY,t);
        });
        return true;
    }
    public static boolean mayObserveBackflow(ItemStack book,WaterworksObservation.Site s){
        return reproduced(book,s)&&!entry(book).contains("Backflow");
    }
    public static boolean backflowRecorded(ItemStack book,WaterworksObservation.Site s){
        var t=entry(book);
        return reproduced(book,s)&&t.contains("Backflow",Tag.TAG_BYTE)&&t.getByte("Backflow")==1;
    }
    public static boolean recordBackflow(ServerLevel l,ItemStack book,WaterworksObservation.Site s){
        if(!mayObserveBackflow(book,s)||!WaterworksObservation.flowClear(l,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound(KEY);t.putBoolean("Backflow",true);tag.put(KEY,t);
        });
        return true;
    }
    public static void summary(ServerPlayer p,ItemStack book){
        var t=entry(book);if(!valid(t))return;
        var s=new WaterworksObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        p.displayClientMessage(Component.translatable(t.getInt("Flags")!=3?
                "story.whileaway.waterworks.incomplete":reproduced(book,s)?
                "story.whileaway.waterworks.reproduced":"story.whileaway.waterworks.hint"),false);
        if(backflowRecorded(book,s))p.displayClientMessage(Component.translatable("story.whileaway.waterworks.backflow_record"),false);
        else if(mayObserveBackflow(book,s))p.displayClientMessage(Component.translatable("story.whileaway.waterworks.backflow_hint"),false);
    }
    public static boolean read(ServerPlayer p,ItemStack book,BlockPos pos){
        if(!p.isAlive()||p.isSpectator())return false;
        var l=p.serverLevel();var s=WaterworksObservation.locate(l,pos);if(s==null)return false;
        int fact=WaterworksObservation.fact(s,pos);
        if(fact!=0){
            boolean changed=record(book,s,fact);
            p.displayClientMessage(Component.translatable(!changed?"story.whileaway.waterworks.repeat":
                    fact==1?"story.whileaway.waterworks.inlet":"story.whileaway.waterworks.outlet"),false);
            if(flags(book,s)==3)summary(p,book);
            return true;
        }
        if(flags(book,s)!=3){
            p.displayClientMessage(Component.translatable("story.whileaway.waterworks.incomplete"),false);
            return true;
        }
        p.displayClientMessage(Component.translatable("story.whileaway.waterworks.levels",
                WaterworksObservation.level(l,s.inlet()),WaterworksObservation.level(l,s.outlet())),false);
        if(reproduced(book,s)){
            if(pos.equals(s.outlet())&&mayObserveBackflow(book,s)){
                if(!io.github.whileaway.BackflowEvents.offer(p,book,s))
                    p.displayClientMessage(Component.translatable("story.whileaway.waterworks.backflow_unavailable"),false);
            }else summary(p,book);
        }else if(reproduce(l,book,s))summary(p,book);
        else p.displayClientMessage(Component.translatable("story.whileaway.waterworks.hint"),false);
        return true;
    }
}
