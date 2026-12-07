package io.github.whileaway.content;

import io.github.whileaway.StoryEvents;
import io.github.whileaway.WhileAway;
import io.github.whileaway.core.AnnexLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Optional local puzzle record. Never changes story progress or world blocks. */
public final class AnnexNotebook {
    private static final String KEY="whileawayAnnex";
    private AnnexNotebook(){}

    public static int flags(ItemStack stack,AnnexObservation.Site site){
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        if(!tag.contains("Origin")||tag.getLong("Origin")!=site.origin().asLong()
                ||tag.getInt("Rotation")!=site.turns())return 0;
        return tag.getInt("Flags")&AnnexLogic.MASK;
    }
    public static BlockPos recordedOrigin(ItemStack stack){
        if(!hasBothRecords(stack))return null;
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        return BlockPos.of(tag.getLong("Origin"));
    }
    public static boolean hasBothRecords(ItemStack stack){
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        return tag.contains("Origin")&&tag.getInt("Rotation")>=0&&tag.getInt("Rotation")<4
                &&(tag.getInt("Flags")&3)==3;
    }
    public static void store(ItemStack stack,AnnexObservation.Site site,int flags){
        boolean offered=echoOffered(stack,site);
        boolean trace=ShadowTraceNotebook.recorded(stack,site);
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var entry=new net.minecraft.nbt.CompoundTag();
            entry.putLong("Origin",site.origin().asLong());
            entry.putInt("Rotation",site.turns());
            entry.putInt("Flags",flags&AnnexLogic.MASK);
            if(offered&&AnnexLogic.completed(flags))entry.putBoolean("EchoOffered",true);
            if(trace&&AnnexLogic.completed(flags))entry.putBoolean("WallTrace",true);
            else tag.remove("whileawayShadowComparison");
            tag.put(KEY,entry);
        });
    }
    public static boolean echoOffered(ItemStack stack,AnnexObservation.Site site){
        return AnnexLogic.completed(flags(stack,site))
                &&stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag()
                    .getCompound(KEY).getBoolean("EchoOffered");
    }
    public static boolean markEchoOffered(ItemStack stack,AnnexObservation.Site site){
        if(!AnnexLogic.completed(flags(stack,site))||echoOffered(stack,site))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var entry=tag.getCompound(KEY);
            entry.putBoolean("EchoOffered",true);tag.put(KEY,entry);
        });
        return true;
    }
    private static void offerEcho(ServerPlayer player,ItemStack notebook,AnnexObservation.Site site){
        if(echoOffered(notebook,site))return;
        if(io.github.whileaway.AnnexEchoOffer.offer(player,site)){
            markEchoOffered(notebook,site);
            StoryEvents.sound(player,WhileAway.KNOCK.get(),SoundSource.BLOCKS,site.at(10,2,7),.42f);
            player.displayClientMessage(Component.translatable("story.whileaway.annex.echo"),false);
        }else player.displayClientMessage(Component.translatable("story.whileaway.annex.echo_deferred"),false);
    }
    public static boolean read(ServerPlayer player,ItemStack notebook,BlockPos clicked){
        if(!player.isAlive()||player.isSpectator())return false;
        var state=player.serverLevel().getBlockState(clicked);
        if(!state.is(net.minecraft.world.level.block.Blocks.COPPER_BULB)
                && !(player.serverLevel().getBlockEntity(clicked) instanceof net.minecraft.world.level.block.entity.SignBlockEntity))
            return false;
        var site=AnnexObservation.locate(player.serverLevel(),clicked);
        if(site==null)return false;
        if(io.github.whileaway.ShadowTraceEvents.read(player,notebook,site,clicked))return true;
        int before=flags(notebook,site), sign=AnnexObservation.signAt(site,clicked);
        if(sign!=0){
            int next=AnnexLogic.read(before,sign);
            store(notebook,site,next);
            player.displayClientMessage(Component.translatable(sign==AnnexLogic.OCCUPIED
                    ?"story.whileaway.annex.occupied":"story.whileaway.annex.empty"),false);
            if((next&3)==3)ShelterNotebook.showComparison(player,notebook);
            if((next&3)==3&&!AnnexLogic.completed(next))
                player.displayClientMessage(Component.translatable("story.whileaway.annex.instructions"),false);
            return true;
        }
        if((before&3)!=3){
            player.displayClientMessage(Component.translatable("story.whileaway.annex.first_records"),false);
            return true;
        }
        if(AnnexLogic.completed(before)){
            player.displayClientMessage(Component.translatable("story.whileaway.annex.recorded"),false);
            if(AnnexObservation.compare(player.serverLevel(),site,3)==AnnexLogic.MASK)
                offerEcho(player,notebook,site);
            return true;
        }
        int after=AnnexObservation.compare(player.serverLevel(),site,before);
        if(!AnnexLogic.completed(after)){
            player.displayClientMessage(Component.translatable("story.whileaway.annex.mismatch"),false);
            return true;
        }
        store(notebook,site,after);
        player.displayClientMessage(Component.translatable("story.whileaway.annex.match"),false);
        offerEcho(player,notebook,site);
        return true;
    }
}
