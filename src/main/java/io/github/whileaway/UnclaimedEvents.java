package io.github.whileaway;

import io.github.whileaway.content.LostPropertyObservation;
import io.github.whileaway.content.LostPropertyNotebook;
import io.github.whileaway.core.UnclaimedLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Private apparition. The parcel is not an item, entity, or world block. */
public final class UnclaimedEvents {
    private record Visit(LostPropertyObservation.Site site,ItemStack book,UnclaimedLogic.State state){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean valid(ServerPlayer p,ItemStack book,LostPropertyObservation.Site s){
        if(!StoryConfig.UNCLAIMED.get()||!EncounterCoordinator.context(p)
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)||!LostPropertyNotebook.mayWitness(book,s))return false;
        var pos=p.blockPosition();var center=s.parcel();
        if(Math.abs((long)pos.getX()-center.getX())>5||Math.abs((long)pos.getZ()-center.getZ())>5
                ||pos.getY()<center.getY()||pos.getY()>center.getY()+2)return false;
        var l=p.serverLevel();
        return LostPropertyObservation.intact(l,s)
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    private static boolean aisle(ServerPlayer p,LostPropertyObservation.Site s){
        var pos=p.blockPosition();
        for(int x=5;x<=7;x++)for(int z=1;z<=11;z++){
            var at=s.at(x,1,z);
            if(at.getX()==pos.getX()&&at.getZ()==pos.getZ())return true;
        }
        return false;
    }
    public static boolean offer(ServerPlayer p,ItemStack book,LostPropertyObservation.Site s){
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p))return false;
        long now=p.serverLevel().getGameTime();
        if(!UnclaimedLogic.canStart(now,LAST.getOrDefault(p,-1L))||!valid(p,book,s)
                ||!EncounterCoordinator.reserve(p,Kind.UNCLAIMED))return false;
        ACTIVE.put(p,new Visit(s,book,UnclaimedLogic.begin(now)));LAST.put(p,now);
        p.displayClientMessage(Component.translatable("story.whileaway.lost.unclaimed_begin"),true);
        return true;
    }
    private static void send(ServerPlayer p,Visit v,boolean active){
        PacketDistributor.sendToPlayer(p,new UnclaimedPayload(v.site().origin(),v.site().turns(),v.state().start(),active));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime();
        var target=Vec3.atCenterOf(v.site().parcel());
        var delta=target.subtract(p.getEyePosition());
        double distance=delta.lengthSqr();
        boolean range=aisle(p,v.site())&&distance>=6.25&&distance<=49;
        double gaze=distance>0?p.getLookAngle().dot(delta.normalize()):1;
        var step=UnclaimedLogic.step(v.state(),now,
                EncounterCoordinator.active(p,Kind.UNCLAIMED)&&valid(p,v.book(),v.site()),range,gaze);
        switch(step.cue()){
            case CANCEL -> {ACTIVE.remove(p);send(p,v,false);return;}
            case SHOW -> {
                send(p,v,true);
                StoryEvents.sound(p,WhileAway.POST_SHELF_REPLY.get(),SoundSource.BLOCKS,v.site().parcel(),.26f);
                p.displayClientMessage(Component.translatable("story.whileaway.lost.unclaimed_behind"),true);
            }
            case HIDE -> {
                send(p,v,false);
                StoryEvents.sound(p,WhileAway.WEATHER_HUSH.get(),SoundSource.AMBIENT,v.site().parcel(),.24f);
                p.displayClientMessage(Component.translatable("story.whileaway.lost.unclaimed_vanish"),true);
            }
            case COMPLETE -> {
                ACTIVE.remove(p);send(p,v,false);
                if(LostPropertyNotebook.recordWitness(v.book(),v.site()))
                    p.displayClientMessage(Component.translatable("story.whileaway.lost.unclaimed_record"),false);
                return;
            }
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(v.site(),v.book(),step.state()));
    }
}
