package io.github.whileaway;

import io.github.whileaway.content.TransferNotebook;
import io.github.whileaway.content.TransferObservation;
import io.github.whileaway.content.TransferEchoSpace;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.core.TransferEchoLogic;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Private blank-docket anomaly. No physical paper, entity or world mutation. */
public final class TransferEchoEvents {
    private record Visit(TransferObservation.Site site,ItemStack book,long start,long last){}
    private static final WeakHashMap<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean valid(ServerPlayer p,ItemStack book,TransferObservation.Site s){
        if(!StoryConfig.TRANSFER_ECHO.get()||!EncounterCoordinator.context(p)||p.getHealth()<8
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)||!TransferNotebook.mayEcho(book,s)
                ||!TransferEchoSpace.inRoom(s,p.blockPosition()))return false;
        var l=p.serverLevel();
        return TransferObservation.intact(l,s)&&TransferObservation.markers(l,s)
                &&TransferEchoSpace.clear(l,s,q->ListenerEvents.loaded(l,q))
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    public static boolean offer(ServerPlayer p,ItemStack book,TransferObservation.Site s){
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p)||!valid(p,book,s))return false;
        long now=p.serverLevel().getGameTime();
        if(!TransferEchoLogic.canStart(now,LAST.getOrDefault(p,-1L))||!EncounterCoordinator.reserve(p,Kind.TRANSFER))return false;
        ACTIVE.put(p,new Visit(s,book,now,now));LAST.put(p,now);
        StoryEvents.sound(p,WhileAway.WEATHER_INSTRUMENT.get(),SoundSource.BLOCKS,s.at(11,1,4),.20f);
        p.displayClientMessage(Component.translatable("story.whileaway.transfer_echo.begin"),true);
        return true;
    }
    private static void send(ServerPlayer p,Visit v,int phase){
        PacketDistributor.sendToPlayer(p,new TransferEchoPayload(v.site().origin(),v.site().turns(),v.start(),phase));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime();var s=v.site();
        switch(TransferEchoLogic.step(v.start(),v.last(),now,EncounterCoordinator.active(p,Kind.TRANSFER)&&valid(p,v.book(),s))){
            case CANCEL -> {ACTIVE.remove(p);send(p,v,0);return;}
            case SHOW -> {
                send(p,v,1);
                StoryEvents.sound(p,WhileAway.POST_SHELF_REPLY.get(),SoundSource.BLOCKS,s.at(11,1,4),.22f);
                p.displayClientMessage(Component.translatable("story.whileaway.transfer_echo.appear"),true);
            }
            case RISE -> {
                send(p,v,2);
                StoryEvents.sound(p,WhileAway.WEATHER_REVERSE.get(),SoundSource.BLOCKS,s.at(11,1,4),.25f);
                p.displayClientMessage(Component.translatable("story.whileaway.transfer_echo.rise"),true);
            }
            case REPLY -> {
                StoryEvents.sound(p,WhileAway.DISPATCH_REPLY.get(),SoundSource.BLOCKS,s.at(4,1,3),.25f);
                p.displayClientMessage(Component.translatable("story.whileaway.transfer_echo.reply"),true);
            }
            case FALL -> {send(p,v,3);StoryEvents.sound(p,WhileAway.POST_WOOD_KNOCK.get(),SoundSource.BLOCKS,s.at(11,1,4),.18f);}
            case HIDE -> {send(p,v,0);p.displayClientMessage(Component.translatable("story.whileaway.transfer_echo.vanish"),true);}
            case COMPLETE -> {
                ACTIVE.remove(p);send(p,v,0);
                if(TransferNotebook.recordEcho(p.serverLevel(),v.book(),s))TransferNotebook.summary(p,v.book());
                return;
            }
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(s,v.book(),v.start(),now));
    }
}
