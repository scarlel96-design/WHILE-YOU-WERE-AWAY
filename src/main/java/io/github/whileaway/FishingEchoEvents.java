package io.github.whileaway;

import io.github.whileaway.content.FishingEchoSpace;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.core.FishingEchoLogic;
import io.github.whileaway.entity.Wayfarer;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Private fishing-side anomaly. Never modifies bobber, catch, water, loot or terrain. */
public final class FishingEchoEvents {
    private record Cast(UUID hook,BlockPos anchor,BlockPos surface,FishingEchoLogic.Wait dwell){}
    private record Visit(UUID hook,BlockPos anchor,BlockPos surface,FishingEchoSpace.Line line,long start,long last){}
    private final WeakHashMap<ServerPlayer,Cast> casts=new WeakHashMap<>();
    private final WeakHashMap<ServerPlayer,Visit> visits=new WeakHashMap<>();
    private final WeakHashMap<ServerPlayer,Long> lastOffer=new WeakHashMap<>();
    private static boolean loaded(ServerPlayer p,BlockPos at){return ListenerEvents.loaded(p.serverLevel(),at);}
    private static boolean awayFromHome(ServerPlayer p){
        var b=p.getRespawnPosition();
        return b==null||!Level.OVERWORLD.equals(p.getRespawnDimension())||b.distSqr(p.blockPosition())>1024;
    }
    private static boolean context(ServerPlayer p){
        return StoryConfig.FISHING_ECHO.get()&&EncounterCoordinator.context(p)&&p.onGround()&&!p.isPassenger()
                &&!p.isInWater()&&p.getHealth()>=8&&awayFromHome(p)&&FishingEchoLogic.dusk(p.serverLevel().getDayTime())
                &&loaded(p,p.blockPosition())
                &&(p.getMainHandItem().is(Items.FISHING_ROD)||p.getOffhandItem().is(Items.FISHING_ROD))
                &&p.serverLevel().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),m->m.getTarget()==p).isEmpty()
                &&p.serverLevel().getEntitiesOfClass(Wayfarer.class,p.getBoundingBox().inflate(24)).isEmpty();
    }
    private static BlockPos surface(ServerPlayer p){
        var hook=p.fishing;
        if(hook==null||!hook.isAlive()||hook.level()!=p.level()||hook.getOwner()!=p)return null;
        var s=FishingEchoSpace.surface(p.serverLevel(),hook.blockPosition(),q->loaded(p,q));
        return s!=null&&p.serverLevel().canSeeSky(s.above())?s:null;
    }
    private static boolean sight(ServerPlayer p,BlockPos at){
        var a=p.blockPosition();var l=p.serverLevel();
        for(int x=Math.min(a.getX(),at.getX())>>4;x<=(Math.max(a.getX(),at.getX())>>4);x++)
            for(int z=Math.min(a.getZ(),at.getZ())>>4;z<=(Math.max(a.getZ(),at.getZ())>>4);z++)
                if(l.getChunkSource().getChunkNow(x,z)==null)return false;
        return l.clip(new ClipContext(p.getEyePosition(),Vec3.atCenterOf(at.above()),ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
    }
    private static boolean clear(ServerPlayer p,FishingEchoSpace.Line line){
        if(!FishingEchoSpace.clear(p.serverLevel(),line,q->loaded(p,q)))return false;
        for(int i=-3;i<=3;i++)if(!p.serverLevel().canSeeSky(line.at(i).above()))return false;
        return true;
    }
    private void offer(ServerPlayer p,Cast c,long now){
        var line=FishingEchoSpace.propose(c.anchor(),c.surface());
        if(line==null||!clear(p,line)||!FishingEchoSpace.separate(line,c.surface())
                ||!sight(p,line.at(-3))||!sight(p,line.center())||!sight(p,line.at(3))
                ||!HorizonEvents.outsideFacilities(p)||!EncounterCoordinator.reserve(p,Kind.FISHING))return;
        visits.put(p,new Visit(c.hook(),c.anchor(),c.surface(),line,now,now));lastOffer.put(p,now);
        StoryEvents.sound(p,WhileAway.WEATHER_HUSH.get(),SoundSource.AMBIENT,line.center().above(),.32f);
        p.displayClientMessage(Component.translatable("story.whileaway.fishing_echo.begin"),true);
    }
    private static void trace(ServerPlayer p,FishingEchoSpace.Line line,int extent){
        boolean even=line.turns()%2==0;
        for(int i=-extent;i<=extent;i++){
            var at=line.at(i);
            // Owner-only ink, not a vanilla bite, splash or catch cue.
            p.serverLevel().sendParticles(p,ParticleTypes.SQUID_INK,false,at.getX()+.5,at.getY()+1.04,at.getZ()+.5,
                    3,even?.28:.035,.015,even?.035:.28,0.0);
        }
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){casts.remove(p);visits.remove(p);lastOffer.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        long now=p.serverLevel().getGameTime();var v=visits.get(p);
        if(v!=null){
            var s=context(p)?surface(p):null;
            boolean valid=s!=null&&p.fishing!=null&&v.hook().equals(p.fishing.getUUID())
                    &&v.anchor().distSqr(p.blockPosition())<=2&&v.surface().distSqr(s)<=1
                    &&FishingEchoSpace.separate(v.line(),s)&&clear(p,v.line())
                    &&EncounterCoordinator.active(p,Kind.FISHING);
            if(valid&&(now-v.start())%20==0)valid=HorizonEvents.outsideFacilities(p)&&sight(p,v.line().center());
            switch(FishingEchoLogic.step(v.start(),v.last(),now,valid)){
                case CANCEL -> {visits.remove(p);return;}
                case LINE -> p.displayClientMessage(Component.translatable("story.whileaway.fishing_echo.line"),true);
                case WRONG -> {
                    StoryEvents.sound(p,WhileAway.WEATHER_REVERSE.get(),SoundSource.AMBIENT,v.line().center().above(),.32f);
                    p.displayClientMessage(Component.translatable("story.whileaway.fishing_echo.wrong"),true);
                }
                case FADE -> {
                    StoryEvents.sound(p,WhileAway.DISPATCH_ABSENT.get(),SoundSource.AMBIENT,v.line().at(3).above(),.25f);
                    p.displayClientMessage(Component.translatable("story.whileaway.fishing_echo.fade"),true);
                }
                case COMPLETE -> {
                    visits.remove(p);SiltjawEvents.arm(p,v.line());p.displayClientMessage(Component.translatable("story.whileaway.fishing_echo.end"),true);return;
                }
                case NONE -> {}
            }
            int extent=FishingEchoLogic.extent(now-v.start());
            if(now!=v.last()&&extent>=0)trace(p,v.line(),extent);
            visits.put(p,new Visit(v.hook(),v.anchor(),v.surface(),v.line(),v.start(),now));return;
        }
        if(p.tickCount%FishingEchoLogic.SAMPLE!=0)return;
        if(!FishingEchoLogic.canStart(now,lastOffer.getOrDefault(p,-1L))||!context(p)||!EncounterCoordinator.mayOffer(p)){
            casts.remove(p);return;
        }
        var s=surface(p);
        if(s==null||p.fishing==null||FishingEchoSpace.propose(p.blockPosition(),s)==null){casts.remove(p);return;}
        var prior=casts.get(p);var id=p.fishing.getUUID();
        boolean same=prior!=null&&prior.hook().equals(id)&&prior.anchor().distSqr(p.blockPosition())<=1&&prior.surface().distSqr(s)<=1;
        var wait=FishingEchoLogic.sample(prior==null?null:prior.dwell(),now,same);
        if(wait==null){casts.remove(p);return;}
        boolean continued=same&&wait.start()==prior.dwell().start();
        var cast=new Cast(id,continued?prior.anchor():p.blockPosition().immutable(),continued?prior.surface():s,wait);
        if(FishingEchoLogic.ready(wait)){casts.remove(p);offer(p,cast,now);}
        else casts.put(p,cast);
    }
}
