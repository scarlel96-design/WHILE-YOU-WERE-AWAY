package io.github.whileaway;

import io.github.whileaway.content.HomeEchoSpace;
import io.github.whileaway.content.ThresholdSpace;
import io.github.whileaway.content.HomeEchoNotebook;
import io.github.whileaway.core.HomeEchoLogic;
import io.github.whileaway.core.ThresholdLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Optional echo of the current home. It does not establish a historical memory. */
public final class HomeEchoEvents {
    private record Site(BlockPos bed,ThresholdSpace.Door door){}
    private record Arm(Site site,long at,long last,HomeEchoLogic.Return habit){}
    private record Visit(Site site,long start,long last){}
    private record Record(Site site,long at){}
    private static final WeakHashMap<ServerPlayer,Arm> ARMED=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Record> PENDING=new WeakHashMap<>();
    private final WeakHashMap<ServerPlayer,Visit> active=new WeakHashMap<>();
    public static void arm(ServerPlayer p,BlockPos bed,ThresholdSpace.Door door){
        if(!StoryConfig.HOME_ECHO.get())return;
        long now=p.serverLevel().getGameTime();
        ARMED.put(p,new Arm(new Site(bed.immutable(),door),now,-1,HomeEchoLogic.empty()));
    }
    private static boolean identity(ServerPlayer p,Site s){
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&p.level().dimension().equals(Level.OVERWORLD)
                &&s.bed().equals(ThresholdEvents.bed(p));
    }
    private static boolean valid(ServerPlayer p,Site s){
        return StoryConfig.HOME_ECHO.get()&&ThresholdEvents.context(p)&&identity(p,s)
                &&ThresholdEvents.home(p,s.bed())&&ThresholdLogic.night(p.serverLevel().getDayTime())
                &&s.door().lower().distSqr(p.blockPosition())<=25
                &&HomeEchoSpace.clear(p.serverLevel(),s.door(),p.blockPosition(),q->ThresholdEvents.loaded(p,q));
    }
    private static void send(ServerPlayer p,Visit v,boolean show){
        var d=v.site().door();
        PacketDistributor.sendToPlayer(p,new HomeEchoPayload(d.lower(),d.inside().get2DDataValue(),v.start(),show));
    }
    public static void collect(ServerPlayer p,ItemStack stack){
        if(!stack.is(WhileAway.RAIL_SURVEY_KIT.get()))return;
        var r=PENDING.get(p);if(r==null)return;
        if(!StoryConfig.HOME_ECHO.get()||!identity(p,r.site())
                ||!HomeEchoLogic.recordWindow(p.serverLevel().getGameTime(),r.at(),r.site().bed().distSqr(p.blockPosition()))){
            PENDING.remove(p);return;
        }
        if(!EncounterCoordinator.context(p)||!ThresholdEvents.home(p,r.site().bed())
                ||!r.site().door().equals(ThresholdSpace.inspect(p.serverLevel(),r.site().door().lower(),p.blockPosition(),
                    q->ThresholdEvents.loaded(p,q))))return;
        PENDING.remove(p);
        p.displayClientMessage(Component.translatable(HomeEchoNotebook.remember(stack)?
                "story.whileaway.home_echo.recorded":"story.whileaway.home_echo.repeat"),false);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ARMED.remove(p);PENDING.remove(p);active.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        long now=p.serverLevel().getGameTime();var v=active.get(p);
        if(v!=null){
            var cue=HomeEchoLogic.step(v.start(),v.last(),now,
                    valid(p,v.site())&&EncounterCoordinator.active(p,Kind.HOME_ECHO));
            switch(cue){
                case CANCEL -> {active.remove(p);send(p,v,false);return;}
                case SHOW -> {
                    send(p,v,true);
                    StoryEvents.sound(p,WhileAway.WEATHER_HUSH.get(),SoundSource.AMBIENT,HomeEchoSpace.replica(v.site().door()),.22f);
                    p.displayClientMessage(Component.translatable("story.whileaway.home_echo.appear"),true);
                }
                case HIDE -> {
                    send(p,v,false);
                    p.displayClientMessage(Component.translatable("story.whileaway.home_echo.gone"),true);
                }
                case COMPLETE -> {
                    active.remove(p);send(p,v,false);PENDING.put(p,new Record(v.site(),now));
                    p.displayClientMessage(Component.translatable("story.whileaway.home_echo.hint"),false);return;
                }
                case NONE -> {}
            }
            active.put(p,new Visit(v.site(),v.start(),now));return;
        }
        if(p.tickCount%HomeEchoLogic.SAMPLE!=0)return;
        var record=PENDING.get(p);
        if(record!=null&&(!identity(p,record.site())||!HomeEchoLogic.recordWindow(now,record.at(),0)))PENDING.remove(p);
        var arm=ARMED.get(p);if(arm==null)return;
        if(!StoryConfig.HOME_ECHO.get()||!identity(p,arm.site())||HomeEchoLogic.expired(now,arm.at())){
            ARMED.remove(p);return;
        }
        var habit=arm.last()<0||now-arm.last()!=HomeEchoLogic.SAMPLE?HomeEchoLogic.empty():arm.habit();
        boolean sheltered=ThresholdEvents.context(p)&&ThresholdEvents.home(p,arm.site().bed());
        habit=HomeEchoLogic.sample(habit,arm.site().bed().distSqr(p.blockPosition()),sheltered);
        ARMED.put(p,new Arm(arm.site(),arm.at(),now,habit));
        if(!HomeEchoLogic.ready(habit,now,arm.at())||!valid(p,arm.site())||!EncounterCoordinator.mayOffer(p)
                ||!HorizonEvents.outsideFacilities(p)||!EncounterCoordinator.reserve(p,Kind.HOME_ECHO))return;
        ARMED.remove(p);active.put(p,new Visit(arm.site(),now,now));
        StoryEvents.sound(p,WhileAway.POST_WOOD_KNOCK.get(),SoundSource.BLOCKS,HomeEchoSpace.replica(arm.site().door()),.24f);
        p.displayClientMessage(Component.translatable("story.whileaway.home_echo.begin"),true);
    }
}
