package io.github.whileaway.content;

import io.github.whileaway.*;
import io.github.whileaway.core.EncounterTempo.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.PacketDistributor;

/** Independent shift record and deferred presentation on one notebook. */
public final class ExcavationNotebook {
    private static final String KEY="whileawayExcavation";
    private ExcavationNotebook(){}
    private static net.minecraft.nbt.CompoundTag entry(ItemStack book){
        return book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    private static boolean valid(net.minecraft.nbt.CompoundTag tag){
        return tag.contains("Origin",Tag.TAG_LONG)&&tag.contains("Rotation",Tag.TAG_INT)
                &&tag.getInt("Rotation")>=0&&tag.getInt("Rotation")<4;
    }
    public static int flags(ItemStack book,ExcavationObservation.Site s){
        var tag=entry(book);
        if(!valid(tag)||tag.getLong("Origin")!=s.origin().asLong()||tag.getInt("Rotation")!=s.turns())return 0;
        return tag.getInt("Flags")&3;
    }
    public static boolean offered(ItemStack book,ExcavationObservation.Site s){
        return flags(book,s)==3&&entry(book).getBoolean("Offered");
    }
    public static void store(ItemStack book,ExcavationObservation.Site s,int flags){
        boolean prior=offered(book,s);
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var record=new net.minecraft.nbt.CompoundTag();
            record.putLong("Origin",s.origin().asLong());record.putInt("Rotation",s.turns());
            record.putInt("Flags",flags&3);
            if(prior&&(flags&3)==3)record.putBoolean("Offered",true);
            tag.put(KEY,record);
        });
    }
    public static boolean markOffered(ItemStack book,ExcavationObservation.Site s){
        if(flags(book,s)!=3||offered(book,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var record=tag.getCompound(KEY);record.putBoolean("Offered",true);tag.put(KEY,record);
        });
        return true;
    }
    public static void summary(ServerPlayer p,ItemStack book){
        var record=entry(book);
        if(valid(record)&&(record.getInt("Flags")&3)==3)
            p.displayClientMessage(Component.translatable("story.whileaway.excavation.compare"),false);
    }
    public static boolean read(ServerPlayer p,ItemStack book,BlockPos clicked){
        if(!p.isAlive()||p.isSpectator())return false;
        var s=ExcavationObservation.locate(p.serverLevel(),clicked);
        if(s==null)return false;
        int fact=ExcavationObservation.fact(s,clicked);
        int before=flags(book,s),after=before|fact;
        store(book,s,after);
        p.displayClientMessage(Component.translatable("story.whileaway.excavation."+
                (before==after?"repeat":fact==1?"stopped":"absent")),false);
        if(after==3){
            summary(p,book);
            if(!offered(book,s)&&StoryConfig.DEEP_ECHO.get()
                    &&ExcavationObservation.inside(s,p.blockPosition())
                    &&p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                        p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty()
                    &&EncounterCoordinator.reserve(p,Kind.EXCAVATION)){
                markOffered(book,s);
                StoryEvents.sound(p,WhileAway.DRAG.get(),SoundSource.BLOCKS,s.at(4,1,8),.45f);
                PacketDistributor.sendToPlayer(p,new ExcavationPayload(s.origin(),s.turns()));
                p.displayClientMessage(Component.translatable("story.whileaway.excavation.cue"),true);
            }
        }
        return true;
    }
}
