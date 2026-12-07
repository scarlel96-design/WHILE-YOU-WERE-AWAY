package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** A typed observation of a presentation, never an assertion of the player's occupation or past. */
public final class MemoryFragmentNotebook {
    private static final String KEY="whileawayOpeningFragment";
    private MemoryFragmentNotebook(){}
    public static boolean recorded(ItemStack stack,DispatchObservation.Site site){
        var t=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        return site!=null&&site.equals(DispatchNotebook.completedSite(stack))
                &&t.contains("Origin",Tag.TAG_LONG)&&t.contains("Rotation",Tag.TAG_INT)
                &&t.getLong("Origin")==site.origin().asLong()&&t.getInt("Rotation")==site.turns()
                &&t.contains("Observed",Tag.TAG_BYTE)&&t.getByte("Observed")==1;
    }
    public static boolean record(ItemStack stack,DispatchObservation.Site site){
        if(!stack.is(WhileAway.RAIL_SURVEY_KIT.get())||site==null
                ||!site.equals(DispatchNotebook.completedSite(stack))||recorded(stack,site))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var t=new net.minecraft.nbt.CompoundTag();
            t.putLong("Origin",site.origin().asLong());t.putInt("Rotation",site.turns());
            t.putBoolean("Observed",true);tag.put(KEY,t);
        });
        return true;
    }
    public static void summary(ServerPlayer p,ItemStack stack){
        var site=DispatchNotebook.completedSite(stack);if(site==null)return;
        if(!recorded(stack,site)){
            p.displayClientMessage(Component.translatable("story.whileaway.memory_fragment.hint"),false);return;
        }
        p.displayClientMessage(Component.translatable("story.whileaway.memory_fragment.record"),false);
        if(HomeEchoNotebook.recorded(stack))p.displayClientMessage(Component.translatable("story.whileaway.memory_fragment.home_compare"),false);
    }
}
