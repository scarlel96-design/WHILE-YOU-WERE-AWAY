package io.github.whileaway;

import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.content.HorizonTrace;
import io.github.whileaway.content.ShelterNotebook;
import io.github.whileaway.core.HorizonEventLogic;
import io.github.whileaway.core.HorizonEventLogic.Phase;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Optional player-local sky event. No world, actor or campaign writes. */
public final class HorizonEvents {
    private record Visit(BlockPos origin,int turns,HorizonEventLogic.State state,ItemStack notebook){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST_TRACE=new WeakHashMap<>();
    private static final String[] FACILITIES={"rail_signal_office","rail_maintenance_passage",
            "repeated_waiting_hall","observation_annex","return_shelter","abandoned_station","abandoned_excavation","dispatch_archive","weather_station","post_sorting_office","lost_property_depot","waterworks","communal_kitchen","muster_point","transfer_station"};

    public static boolean activeFor(ServerPlayer p){return ACTIVE.containsKey(p);}
    private static boolean eligible(ServerPlayer p){
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!p.isSleeping()
                &&p.level().dimension().equals(Level.OVERWORLD)
                &&StoryConfig.ENCOUNTERS.get()&&StoryConfig.HORIZON_EVENT.get()
                &&StoryStorage.available(p.getServer())&&!SceneRecovery.busy(p)
                &&p.serverLevel().canSeeSky(p.blockPosition().above())
                &&p.serverLevel().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),
                        m->m.getTarget()==p).isEmpty();
    }
    private static boolean clear(ServerPlayer p,BlockPos origin,int turns){
        var level=p.serverLevel();
        return HorizonGeometry.clear(level,origin,turns,
                pos->level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null);
    }
    /** Reject loaded facilities near the observer, including the rest shelter. */
    public static boolean outsideFacilities(ServerPlayer p){
        var level=p.serverLevel();var pos=p.blockPosition();
        var registry=level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
            var chunk=level.getChunkSource().getChunkNow((pos.getX()>>4)+x,(pos.getZ()>>4)+z);
            if(chunk==null)continue;
            for(String name:FACILITIES){
                var structure=registry.get(WhileAway.id(name));
                if(structure==null)continue;
                var start=chunk.getStartForStructure(structure);
                if(start==null||!start.isValid())continue;
                var box=start.getBoundingBox();
                if(name.equals("abandoned_excavation")
                        &&(pos.getY()<box.minY()-32||pos.getY()>box.maxY()+32))continue;
                if(pos.getX()>=box.minX()-32&&pos.getX()<=box.maxX()+32
                        &&pos.getZ()>=box.minZ()-32&&pos.getZ()<=box.maxZ()+32)return false;
            }
        }
        return true;
    }

    public static boolean offer(ServerPlayer p,ItemStack book){
        if(!EncounterCoordinator.mayOffer(p)||ACTIVE.containsKey(p)||!ShelterNotebook.compared(book)||ShelterNotebook.horizonRecorded(book)
                ||!eligible(p)||!ShelterNotebook.awayFromRecordedSites(book,p.blockPosition())
                ||!outsideFacilities(p))return false;
        long now=p.serverLevel().getGameTime();
        if(!HorizonEventLogic.canStart(now,LAST.getOrDefault(p,-1L)))return false;
        int turns=switch(p.getDirection()){case SOUTH->0;case WEST->1;case NORTH->2;case EAST->3;default->0;};
        var origin=p.blockPosition().immutable();
        if(!clear(p,origin,turns)||!EncounterCoordinator.reserve(p,Kind.HORIZON))return false;
        LAST.put(p,now);
        ACTIVE.put(p,new Visit(origin,turns,HorizonEventLogic.start(now),book));
        StoryEvents.sound(p,WhileAway.KNOCK.get(),SoundSource.AMBIENT,origin.above(8),.55f);
        p.displayClientMessage(Component.translatable("story.whileaway.horizon.warning"),false);
        p.displayClientMessage(Component.translatable("story.whileaway.horizon.warning"),true);
        return true;
    }
    public static boolean offerTrace(ServerPlayer p,ItemStack book){
        if(!p.level().dimension().equals(Level.OVERWORLD)||!p.isAlive()||p.isSpectator())return false;
        if(HorizonTrace.noteDeparture(book,p.blockPosition())){
            p.displayClientMessage(Component.translatable("story.whileaway.horizon.trace_departed"),false);
            return false;
        }
        var trace=HorizonTrace.read(book);
        if(!EncounterCoordinator.mayOffer(p)||!HorizonTrace.near(trace,p.blockPosition())||ACTIVE.containsKey(p)||!eligible(p)
                ||!outsideFacilities(p)||!HorizonTrace.clear(p.serverLevel(),trace))return false;
        long now=p.serverLevel().getGameTime(),last=LAST_TRACE.getOrDefault(p,-1L);
        if(last>=0&&(now<last||now-last<600))return false;
        if(!EncounterCoordinator.reserve(p,Kind.TRACE))return false;
        LAST_TRACE.put(p,now);
        PacketDistributor.sendToPlayer(p,new HorizonTracePayload(trace.origin(),trace.turns()));
        p.displayClientMessage(Component.translatable("story.whileaway.horizon.trace_return"),false);
        return true;
    }
    private static void send(ServerPlayer p,Visit v,boolean active){
        PacketDistributor.sendToPlayer(p,new HorizonPayload(v.origin(),v.turns(),active));
    }
    private static void cancel(ServerPlayer p){
        var v=ACTIVE.remove(p);
        if(v!=null)send(p,v,false);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);LAST_TRACE.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);
        if(v==null)return;
        long now=p.serverLevel().getGameTime();
        boolean valid=eligible(p)&&EncounterCoordinator.context(p)
                &&(EncounterCoordinator.active(p,Kind.HORIZON)||now-v.state().started()==HorizonEventLogic.TOTAL)
                &&HorizonGeometry.within(v.origin(),p.blockPosition())
                &&(p.getMainHandItem()==v.notebook()||p.getOffhandItem()==v.notebook())
                &&ShelterNotebook.compared(v.notebook())&&!ShelterNotebook.horizonRecorded(v.notebook())
                &&ShelterNotebook.awayFromRecordedSites(v.notebook(),p.blockPosition());
        // Recheck the complete sky volume before the active phase and every 20 ticks.
        if(valid&&(now%20==0||now-v.state().started()==HorizonEventLogic.WARNING
                ||now-v.state().started()>=HorizonEventLogic.TOTAL))
            valid=clear(p,v.origin(),v.turns())&&outsideFacilities(p);
        var next=HorizonEventLogic.step(v.state(),now,valid);
        if(next.phase()==Phase.END){
            if(HorizonEventLogic.completed(v.state(),now,valid)){
                HorizonTrace.complete(v.notebook(),v.origin(),v.turns());
                p.displayClientMessage(Component.translatable("story.whileaway.horizon.record"),false);
            }
            cancel(p);return;
        }
        ACTIVE.put(p,new Visit(v.origin(),v.turns(),next,v.notebook()));
        if(next.phase()==v.state().phase())return;
        if(next.phase()==Phase.ACTIVE){
            send(p,v,true);
            var source=HorizonGeometry.at(p.blockPosition(),v.turns(),0,2,6);
            StoryEvents.sound(p,WhileAway.HORIZON_TENSION.get(),SoundSource.AMBIENT,source,.8f);
            p.displayClientMessage(Component.translatable("story.whileaway.horizon.active"),true);
        }else if(next.phase()==Phase.RECOVERY){
            send(p,v,false);
            StoryEvents.sound(p,WhileAway.DEPART.get(),SoundSource.AMBIENT,p.blockPosition().above(2),.35f);
            p.displayClientMessage(Component.translatable("story.whileaway.horizon.recovery"),true);
        }
    }
}
