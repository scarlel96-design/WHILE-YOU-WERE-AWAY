package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** A local optional observation. Never asserts a historical fact or unlocks progression. */
public final class HomeEchoNotebook {
    private static final String KEY="whileawayHomeEcho";
    private HomeEchoNotebook(){}
    public static boolean recorded(ItemStack stack){
        var t=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        return t.contains(KEY,Tag.TAG_BYTE)&&t.getByte(KEY)==1;
    }
    public static boolean remember(ItemStack stack){
        if(!stack.is(WhileAway.RAIL_SURVEY_KIT.get())||recorded(stack))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->tag.putBoolean(KEY,true));return true;
    }
    public static void summary(ServerPlayer p,ItemStack stack){
        if(recorded(stack))p.displayClientMessage(Component.translatable("story.whileaway.home_echo.record"),false);
    }
}
