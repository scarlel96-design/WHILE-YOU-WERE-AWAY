package io.github.whileaway;

import io.github.whileaway.content.AnnexObservation;
import io.github.whileaway.content.ShadowTraceSpace;
import io.github.whileaway.content.ShadowTraceNotebook;
import io.github.whileaway.core.ShadowTraceLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Fixed clue at a completed annex; never uses random encounter selection or sound. */
public final class ShadowTraceEvents {
    private record Visit(AnnexObservation.Site site,ItemStack book,ShadowTraceLogic.State state){}
    private record Pending(AnnexObservation.Site site,ItemStack book,long at){}
    private static final WeakHashMap<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Pending> PENDING=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean eligible(ServerPlayer p,ItemStack book,AnnexObservation.Site s){
        if(!StoryConfig.WALL_TRACE.get()||!EncounterCoordinator.context(p)
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)||!ShadowTraceNotebook.completeSource(book,s)
                ||!s.inCorridor(p.blockPosition()))return false;
        var l=p.serverLevel();
        if(!AnnexObservation.intact(l,s)||!ShadowTraceSpace.clear(l,s,q->ListenerEvents.loaded(l,q)))return false;
        var a=s.at(9,1,4);var b=s.at(11,4,10);
        var booth=new AABB(Math.min(a.getX(),b.getX()),Math.min(a.getY(),b.getY()),Math.min(a.getZ(),b.getZ()),
                Math.max(a.getX(),b.getX())+1,Math.max(a.getY(),b.getY())+1,Math.max(a.getZ(),b.getZ())+1);
        return l.getEntitiesOfClass(LivingEntity.class,booth).isEmpty()
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    public static boolean read(ServerPlayer p,ItemStack book,AnnexObservation.Site s,BlockPos clicked){
        if(!p.isShiftKeyDown()||!clicked.equals(s.empty())||!eligible(p,book,s))return false;
        if(ShadowTraceNotebook.recorded(book,s)){ShadowTraceNotebook.summary(p,book);return true;}
        long now=p.serverLevel().getGameTime();var pending=PENDING.get(p);
        if(pending!=null){
            if(pending.book()==book&&pending.site().equals(s)&&ShadowTraceLogic.recordWindow(now,pending.at())){
                PENDING.remove(p);if(ShadowTraceNotebook.record(book,s))ShadowTraceNotebook.summary(p,book);return true;
            }
            PENDING.remove(p);
        }
        if(ACTIVE.containsKey(p))return true;
        if(!EncounterCoordinator.mayOffer(p)||!ShadowTraceLogic.canStart(now,LAST.getOrDefault(p,-1L))
                ||!EncounterCoordinator.reserve(p,Kind.WALL_TRACE))return false;
        ACTIVE.put(p,new Visit(s,book,ShadowTraceLogic.begin(now)));LAST.put(p,now);
        return true;
    }
    private static boolean gaze(ServerPlayer p,AnnexObservation.Site s){
        var local=s.local(p.blockPosition());
        if(local.getZ()<7||local.getZ()>9)return false;
        var eye=p.getEyePosition();var target=ShadowTraceSpace.target(s);var delta=target.subtract(eye);
        if(delta.lengthSqr()<1||p.getLookAngle().dot(delta.normalize())<.88)return false;
        var hit=p.serverLevel().clip(new ClipContext(eye,target,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        return hit.getType()==HitResult.Type.BLOCK&&s.window(hit.getBlockPos(),1);
    }
    private static void send(ServerPlayer p,Visit v,boolean active){
        PacketDistributor.sendToPlayer(p,new ShadowTracePayload(v.site().origin(),v.site().turns(),v.state().start(),active));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);PENDING.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        long now=p.serverLevel().getGameTime();
        var pending=PENDING.get(p);
        if(pending!=null&&(!EncounterCoordinator.context(p)||!StoryConfig.WALL_TRACE.get()
                ||!ShadowTraceLogic.recordWindow(now,pending.at())
                ||(p.getMainHandItem()!=pending.book()&&p.getOffhandItem()!=pending.book())
                ||!ShadowTraceNotebook.completeSource(pending.book(),pending.site())))PENDING.remove(p);
        var v=ACTIVE.get(p);if(v==null)return;
        boolean valid=EncounterCoordinator.active(p,Kind.WALL_TRACE)&&eligible(p,v.book(),v.site());
        var step=ShadowTraceLogic.step(v.state(),now,valid,valid&&gaze(p,v.site()));
        switch(step.cue()){
            case CANCEL -> {ACTIVE.remove(p);send(p,v,false);return;}
            case SHOW -> send(p,v,true);
            case HIDE -> send(p,v,false);
            case COMPLETE -> {ACTIVE.remove(p);send(p,v,false);PENDING.put(p,new Pending(v.site(),v.book(),now));return;}
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(v.site(),v.book(),step.state()));
    }
}
