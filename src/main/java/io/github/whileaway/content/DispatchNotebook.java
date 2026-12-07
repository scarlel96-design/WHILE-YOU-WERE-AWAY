package io.github.whileaway.content;

import io.github.whileaway.EncounterCoordinator;
import io.github.whileaway.StoryEvents;
import io.github.whileaway.WhileAway;
import io.github.whileaway.core.EncounterTempo.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** One archive record per notebook. No campaign authority or world mutation. */
public final class DispatchNotebook {
    private static final String KEY="whileawayDispatchArchive";
    private DispatchNotebook(){}
    private static CompoundTag entry(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    private static boolean valid(CompoundTag t){
        return t.contains("Origin",Tag.TAG_LONG)&&t.contains("Rotation",Tag.TAG_INT)
                &&t.contains("Flags",Tag.TAG_INT)&&t.getInt("Rotation")>=0&&t.getInt("Rotation")<4
                &&(t.getInt("Flags")&~7)==0&&((t.getInt("Flags")&4)==0||(t.getInt("Flags")&3)==3);
    }
    public static int flags(ItemStack stack,DispatchObservation.Site s){
        var t=entry(stack);
        return valid(t)&&t.getLong("Origin")==s.origin().asLong()&&t.getInt("Rotation")==s.turns()?t.getInt("Flags"):0;
    }
    private static void store(ItemStack stack,DispatchObservation.Site s,int flags){
        if(s.turns()<0||s.turns()>3)throw new IllegalArgumentException("Invalid rotation");
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var t=new CompoundTag();t.putLong("Origin",s.origin().asLong());
            t.putInt("Rotation",s.turns());t.putInt("Flags",flags);tag.put(KEY,t);
        });
    }
    public static boolean record(ItemStack stack,DispatchObservation.Site s,int fact){
        if(fact!=1&&fact!=2)return false;
        int before=flags(stack,s),after=before|fact;
        if(before==after)return false;
        store(stack,s,after);return true;
    }
    public static boolean compare(ItemStack stack,DispatchObservation.Site s,boolean matching){
        if(!matching||flags(stack,s)!=3)return false;
        store(stack,s,7);return true;
    }
    public static void summary(ServerPlayer p,ItemStack stack){
        var t=entry(stack);
        if(valid(t))p.displayClientMessage(Component.translatable("story.whileaway.dispatch.summary",
                Component.translatable(t.getInt("Flags")==7?"story.whileaway.dispatch.complete":"story.whileaway.dispatch.incomplete")),false);
    }
    public static boolean read(ServerPlayer p,ItemStack stack,BlockPos clicked){
        if(!p.isAlive()||p.isSpectator())return false;
        var site=DispatchObservation.locate(p.serverLevel(),clicked);
        if(site==null)return false;
        int fact=DispatchObservation.fact(site,clicked);
        if(fact!=0){
            record(stack,site,fact);
            p.displayClientMessage(Component.translatable(fact==1?"story.whileaway.dispatch.departure":"story.whileaway.dispatch.arrival"),false);
            if(flags(stack,site)==3)p.displayClientMessage(Component.translatable("story.whileaway.dispatch.instructions"),false);
            return true;
        }
        int before=flags(stack,site);
        String message;
        if(before==7)message="story.whileaway.dispatch.repeat";
        else if(before!=3)message="story.whileaway.dispatch.first";
        else if(compare(stack,site,DispatchObservation.matches(p.serverLevel(),site))){
            message="story.whileaway.dispatch.match";
            if(EncounterCoordinator.reserve(p,Kind.DISPATCH))
                StoryEvents.sound(p,WhileAway.KNOCK.get(),SoundSource.BLOCKS,site.at(6,4,11),.40f);
        }else message="story.whileaway.dispatch.mismatch";
        p.displayClientMessage(Component.translatable(message),false);
        return true;
    }
}
