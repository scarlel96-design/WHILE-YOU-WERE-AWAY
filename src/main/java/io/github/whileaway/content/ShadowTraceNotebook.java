package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Optional record of the fixed wall anomaly. No hidden-clue count or campaign authority. */
public final class ShadowTraceNotebook {
    private static final String KEY="whileawayAnnex";
    private ShadowTraceNotebook(){}
    public static boolean completeSource(ItemStack book,AnnexObservation.Site s){
        if(s==null||s.turns()<0||s.turns()>3||!book.is(WhileAway.RAIL_SURVEY_KIT.get()))return false;
        var t=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        return t.contains("Origin",Tag.TAG_LONG)&&t.getLong("Origin")==s.origin().asLong()
                &&t.contains("Rotation",Tag.TAG_INT)&&t.getInt("Rotation")==s.turns()
                &&t.contains("Flags",Tag.TAG_INT)&&t.getInt("Flags")==7;
    }
    public static boolean recorded(ItemStack book,AnnexObservation.Site s){
        if(!completeSource(book,s))return false;
        var t=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        return t.contains("WallTrace",Tag.TAG_BYTE)&&t.getByte("WallTrace")==1;
    }
    public static boolean record(ItemStack book,AnnexObservation.Site s){
        if(!completeSource(book,s)||recorded(book,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            tag.remove("whileawayShadowComparison");
            var t=tag.getCompound(KEY);t.putBoolean("WallTrace",true);tag.put(KEY,t);
        });return true;
    }
    public static AnnexObservation.Site completedSite(ItemStack book){
        var t=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        if(!t.contains("Origin",Tag.TAG_LONG)||!t.contains("Rotation",Tag.TAG_INT))return null;
        var s=new AnnexObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        return recorded(book,s)?s:null;
    }
    public static void summary(ServerPlayer p,ItemStack book){
        var t=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        if(!t.contains("Origin",Tag.TAG_LONG)||!t.contains("Rotation",Tag.TAG_INT))return;
        var s=new AnnexObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        if(recorded(book,s))p.displayClientMessage(Component.translatable("story.whileaway.wall_trace.record"),false);
    }
}
