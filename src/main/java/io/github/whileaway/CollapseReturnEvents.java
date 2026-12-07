package io.github.whileaway;

import io.github.whileaway.content.CollapseGeometry;
import io.github.whileaway.content.DispatchNotebook;
import io.github.whileaway.content.DispatchNotebook.CollapseTrace;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.core.CollapseReturnLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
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

/** Return to a recorded observation point. No world writes or campaign authority. */
public final class CollapseReturnEvents {
    private record Visit(CollapseTrace trace,ItemStack book,long start,long last){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean eligible(ServerPlayer p,Visit v){
        var pos=p.blockPosition();var l=p.serverLevel();
        return StoryConfig.COLLAPSE_EVENT.get()&&EncounterCoordinator.context(p)
                &&(p.getMainHandItem()==v.book()||p.getOffhandItem()==v.book())
                &&v.trace().equals(DispatchNotebook.collapseTrace(v.book()))
                &&v.trace().departed()&&!v.trace().examined()
                &&CollapseReturnLogic.near(v.trace().origin().distSqr(pos))
                &&l.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null
                &&l.canSeeSky(pos.above())
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),m->m.getTarget()==p).isEmpty();
    }
    private static boolean clear(ServerPlayer p,Visit v){
        var l=p.serverLevel();return HorizonEvents.outsideFacilities(p)
                &&CollapseGeometry.clear(l,v.trace().origin(),v.trace().turns(),
                    pos->l.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null);
    }
    public static boolean offer(ServerPlayer p,ItemStack book){
        var trace=DispatchNotebook.collapseTrace(book);
        if(trace==null||trace.examined()||!StoryConfig.COLLAPSE_EVENT.get()||!EncounterCoordinator.context(p)
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book))return false;
        if(DispatchNotebook.noteCollapseDeparture(book,p.blockPosition())){
            p.displayClientMessage(Component.translatable("story.whileaway.collapse.return_departed"),false);
            return true;
        }
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p))return false;
        long now=p.serverLevel().getGameTime();
        var v=new Visit(trace,book,now,now);
        if(!CollapseReturnLogic.canStart(now,LAST.getOrDefault(p,-1L))||!eligible(p,v)||!clear(p,v)
                ||!EncounterCoordinator.reserve(p,Kind.COLLAPSE_RETURN))return false;
        ACTIVE.put(p,v);LAST.put(p,now);
        StoryEvents.sound(p,WhileAway.DISPATCH_ABSENT.get(),SoundSource.AMBIENT,
                HorizonGeometry.at(p.blockPosition(),trace.turns(),0,2,5),.36f);
        cue(p,"warning");return true;
    }
    private static void cue(ServerPlayer p,String suffix){
        String key=switch(suffix){
            case "warning" -> "story.whileaway.collapse.return_warning";
            case "appear" -> "story.whileaway.collapse.return_appear";
            case "recovery" -> "story.whileaway.collapse.return_recovery";
            default -> throw new IllegalArgumentException("Unknown collapse return cue");
        };
        p.displayClientMessage(Component.translatable(key),true);
    }
    private static void send(ServerPlayer p,Visit v,boolean active){
        PacketDistributor.sendToPlayer(p,new CollapseReturnPayload(v.trace().origin(),v.trace().turns(),active));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime(),age=now-v.start();
        boolean valid=EncounterCoordinator.active(p,Kind.COLLAPSE_RETURN)&&eligible(p,v);
        if(valid&&(age%10==0||age==CollapseReturnLogic.WARNING||age==CollapseReturnLogic.TOTAL))valid=clear(p,v);
        switch(CollapseReturnLogic.step(v.start(),v.last(),now,valid)){
            case CANCEL -> {ACTIVE.remove(p);send(p,v,false);return;}
            case COMPLETE -> {
                ACTIVE.remove(p);send(p,v,false);
                if(DispatchNotebook.examineCollapse(v.book(),v.trace()))
                    p.displayClientMessage(Component.translatable("story.whileaway.collapse.return_record"),false);
                return;
            }
            case APPEAR -> {send(p,v,true);cue(p,"appear");}
            case RECOVER -> {send(p,v,false);cue(p,"recovery");}
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(v.trace(),v.book(),v.start(),now));
    }
}
