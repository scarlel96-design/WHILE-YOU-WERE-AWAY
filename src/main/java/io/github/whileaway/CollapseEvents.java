package io.github.whileaway;

import io.github.whileaway.content.CollapseGeometry;
import io.github.whileaway.content.DispatchNotebook;
import io.github.whileaway.content.DispatchObservation;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.core.CollapseLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Private distant collapse. Never places blocks or entities. */
public final class CollapseEvents {
    private record Visit(BlockPos origin,int turns,DispatchObservation.Site site,ItemStack book,long start,long last){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean eligible(ServerPlayer p,Visit v){
        return StoryConfig.COLLAPSE_EVENT.get()&&EncounterCoordinator.context(p)
                &&(p.getMainHandItem()==v.book()||p.getOffhandItem()==v.book())
                &&v.site().equals(DispatchNotebook.completedSite(v.book()))
                &&!DispatchNotebook.collapseRecorded(v.book(),v.site())
                &&CollapseGeometry.departed(v.site().origin(),p.blockPosition())
                &&CollapseGeometry.within(v.origin(),p.blockPosition())
                &&p.serverLevel().getChunkSource().getChunkNow(p.blockPosition().getX()>>4,p.blockPosition().getZ()>>4)!=null
                &&p.serverLevel().canSeeSky(p.blockPosition().above())
                &&p.serverLevel().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),m->m.getTarget()==p).isEmpty();
    }
    private static boolean clear(ServerPlayer p,Visit v){
        var l=p.serverLevel();
        return HorizonEvents.outsideFacilities(p)&&CollapseGeometry.clear(l,v.origin(),v.turns(),
                pos->l.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null);
    }
    public static boolean offer(ServerPlayer p,ItemStack book){
        var site=DispatchNotebook.completedSite(book);
        if(site==null||ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p))return false;
        long now=p.serverLevel().getGameTime();
        int turns=switch(p.getDirection()){case SOUTH->0;case WEST->1;case NORTH->2;case EAST->3;default->0;};
        var v=new Visit(p.blockPosition().immutable(),turns,site,book,now,now);
        if(!CollapseLogic.canStart(now,LAST.getOrDefault(p,-1L))||!eligible(p,v)||!clear(p,v)
                ||!EncounterCoordinator.reserve(p,Kind.COLLAPSE))return false;
        ACTIVE.put(p,v);LAST.put(p,now);
        sound(p,v,WhileAway.DISPATCH_DEPARTURE.get(),.40f);
        text(p,"warning");return true;
    }
    private static void text(ServerPlayer p,String suffix){
        p.displayClientMessage(Component.translatable("story.whileaway.collapse."+suffix),true);
    }
    private static void sound(ServerPlayer p,Visit v,net.minecraft.sounds.SoundEvent cue,float volume){
        // Keep the directional cue within audible distance, not at the remote geometry.
        StoryEvents.sound(p,cue,SoundSource.AMBIENT,HorizonGeometry.at(p.blockPosition(),v.turns(),0,2,6),volume);
    }
    private static void send(ServerPlayer p,Visit v,boolean active){
        PacketDistributor.sendToPlayer(p,new CollapsePayload(v.origin(),v.turns(),active));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime(),age=now-v.start();
        boolean ok=EncounterCoordinator.active(p,Kind.COLLAPSE)&&eligible(p,v);
        if(ok&&(age%10==0||age==CollapseLogic.WARNING||age==CollapseLogic.FRACTURE||age==CollapseLogic.TOTAL))
            ok=clear(p,v);
        switch(CollapseLogic.step(v.start(),v.last(),now,ok)){
            case CANCEL -> {ACTIVE.remove(p);send(p,v,false);return;}
            case COMPLETE -> {
                ACTIVE.remove(p);send(p,v,false);
                if(DispatchNotebook.recordCollapse(v.book(),v.site(),v.origin(),v.turns()))
                    p.displayClientMessage(Component.translatable("story.whileaway.collapse.record"),false);
                return;
            }
            case APPEAR -> {send(p,v,true);sound(p,v,WhileAway.HORIZON_TENSION.get(),.62f);text(p,"appear");}
            case FRACTURE -> {sound(p,v,WhileAway.EXCAVATION_CART.get(),.58f);text(p,"fracture");}
            case RECOVER -> {send(p,v,false);text(p,"recovery");}
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(v.origin(),v.turns(),v.site(),v.book(),v.start(),now));
    }
}
