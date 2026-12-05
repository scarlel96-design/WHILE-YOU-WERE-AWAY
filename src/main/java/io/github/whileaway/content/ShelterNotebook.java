package io.github.whileaway.content;

import io.github.whileaway.core.ShelterRecordLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** A separate, site-specific record on the held notebook. */
public final class ShelterNotebook {
    private static final String KEY="whileawayShelter";
    private ShelterNotebook(){}
    private static net.minecraft.nbt.CompoundTag entry(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    public static int flags(ItemStack stack,ShelterObservation.Site site){
        var tag=entry(stack);
        if(!tag.contains("Origin")||tag.getLong("Origin")!=site.origin().asLong()
                ||tag.getInt("Rotation")!=site.turns())return 0;
        return tag.getInt("Flags")&ShelterRecordLogic.MASK;
    }
    public static void store(ItemStack stack,ShelterObservation.Site site,int flags){
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var record=new net.minecraft.nbt.CompoundTag();
            record.putLong("Origin",site.origin().asLong());
            record.putInt("Rotation",site.turns());
            record.putInt("Flags",flags&ShelterRecordLogic.MASK);
            tag.put(KEY,record);
        });
    }
    public static boolean compared(ItemStack stack){
        var record=entry(stack);
        return record.contains("Origin")&&record.getInt("Rotation")>=0
                &&record.getInt("Rotation")<4
                &&ShelterRecordLogic.compared(record.getInt("Flags"),AnnexNotebook.hasBothRecords(stack));
    }
    public static void showComparison(ServerPlayer player,ItemStack stack){
        if(compared(stack))player.displayClientMessage(Component.translatable(
                "story.whileaway.shelter.compare"),false);
    }
    public static boolean read(ServerPlayer player,ItemStack stack,BlockPos clicked){
        if(!player.isAlive()||player.isSpectator())return false;
        var site=ShelterObservation.locate(player.serverLevel(),clicked);
        if(site==null)return false;
        int fact=ShelterObservation.fact(site,clicked);
        int before=flags(stack,site),after=ShelterRecordLogic.record(before,fact);
        store(stack,site,after);
        player.displayClientMessage(Component.translatable(before==after
                ?"story.whileaway.shelter.repeat":fact==ShelterRecordLogic.PENDING
                ?"story.whileaway.shelter.pending":"story.whileaway.shelter.unverified"),false);
        if(after==ShelterRecordLogic.MASK){
            player.displayClientMessage(Component.translatable("story.whileaway.shelter.both"),false);
            showComparison(player,stack);
        }
        return true;
    }
}
