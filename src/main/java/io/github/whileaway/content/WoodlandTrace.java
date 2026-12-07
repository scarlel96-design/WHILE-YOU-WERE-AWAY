package io.github.whileaway.content;

import io.github.whileaway.EncounterCoordinator;
import io.github.whileaway.StoryConfig;
import io.github.whileaway.WhileAway;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Optional field notes, derived only from a completed server-side escape. */
public final class WoodlandTrace {
    public static final int QUIET=1, COVER=2, BOTH=3, LIFE=1200;
    private static final String KEY="whileawayWoodlandTrace";
    private record Trace(BlockPos at,long tick,int method){}
    private static final WeakHashMap<ServerPlayer,Trace> PENDING=new WeakHashMap<>();
    private WoodlandTrace(){}
    public static void forget(ServerPlayer p){PENDING.remove(p);}
    public static boolean validMethod(int method){return method>=QUIET&&method<=BOTH;}
    public static boolean within(long now,long tick,double distance){
        return tick>=0&&now>=tick&&now-tick<=LIFE&&Double.isFinite(distance)&&distance>=0&&distance<=144;
    }
    public static void noteEscape(ServerPlayer p,BlockPos at,int method){
        if(!validMethod(method)||!EncounterCoordinator.context(p)||!StoryConfig.THICKET.get())return;
        PENDING.put(p,new Trace(at.immutable(),p.serverLevel().getGameTime(),method));
        p.displayClientMessage(Component.translatable("story.whileaway.woodland_trace.hint"),false);
    }
    public static int methods(ItemStack stack){
        var t=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        int mask=t.getInt("Methods");
        return t.contains("Methods",Tag.TAG_INT)&&mask>=1&&mask<=3?mask:0;
    }
    public static boolean remember(ItemStack stack,int method){
        if(!stack.is(WhileAway.RAIL_SURVEY_KIT.get())||!validMethod(method))return false;
        int before=methods(stack),after=before|method;
        if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var t=new CompoundTag();t.putInt("Methods",after);tag.put(KEY,t);
        });
        return true;
    }
    public static boolean collect(ServerPlayer p,ItemStack stack){
        var trace=PENDING.get(p);if(trace==null)return false;
        if(!EncounterCoordinator.context(p)||!StoryConfig.THICKET.get()
                ||!within(p.serverLevel().getGameTime(),trace.tick(),trace.at().distSqr(p.blockPosition()))){
            PENDING.remove(p);return false;
        }
        if(!stack.is(WhileAway.RAIL_SURVEY_KIT.get()))return false;
        PENDING.remove(p);
        boolean added=remember(stack,trace.method());
        p.displayClientMessage(Component.translatable(added?"story.whileaway.woodland_trace.recorded":
                "story.whileaway.woodland_trace.repeat"),false);
        return true;
    }
    public static void summary(ServerPlayer p,ItemStack stack){
        int methods=methods(stack);if(methods==0)return;
        if((methods&QUIET)!=0)p.displayClientMessage(Component.translatable("story.whileaway.woodland_trace.quiet"),false);
        if((methods&COVER)!=0)p.displayClientMessage(Component.translatable("story.whileaway.woodland_trace.cover"),false);
        p.displayClientMessage(Component.translatable("story.whileaway.woodland_trace.limit"),false);
    }
}
