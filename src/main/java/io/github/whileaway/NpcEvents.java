package io.github.whileaway;

import io.github.whileaway.entity.StoryNpc;
import io.github.whileaway.core.YeoulRoutine;
import io.github.whileaway.core.ResidentDecision;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** First real campaign NPC adapter: Yeoul chooses a place beside the return light.
 * No item/reward transaction, building edit, time limit, camera lock or forced teleport. */
public final class NpcEvents {
    public static final String ID="yeoul_return_light", STORY="npc:yeoul";
    public static boolean isNpc(StoryActorRecord r){return ID.equals(r.eventId);}
    /** Scene presence is not ownership: a resident survives independently, but an unfinished
     * witnessed event cannot materialize/advance while every eligible witness is absent. */
    public static ServerPlayer witness(ServerLevel level,BlockPos anchor) {
        return level.players().stream().filter(p->p.isAlive()&&!p.isSpectator()&&p.blockPosition().distSqr(anchor)<=24*24)
            .min(Comparator.comparingDouble(p->p.blockPosition().distSqr(anchor))).orElse(null);
    }
    public static boolean hasWitness(net.minecraft.server.MinecraftServer server,StoryActorRecord r) {
        if(r.checkpoint.checkpoint==4)return true; // Completion does not make the resident player-owned.
        for(var level:server.getAllLevels())if(level.dimension().location().toString().equals(r.dimension))
            return witness(level,r.position)!=null;
        return false;
    }
    public static StoryActorRecord begin(ServerPlayer player,BlockPos start,BlockPos home) {
        var server=player.getServer();if(!StoryStorage.available(server))return null;
        var d=NarrativeData.get(server);var existing=d.actors.get(STORY);if(existing!=null)return existing;
        var level=player.serverLevel();var npc=WhileAway.STORY_NPC.get().create(level);
        if(npc==null||!clear(level,start)||!clear(level,home))return null;
        npc.moveTo(start.getX()+.5,start.getY(),start.getZ()+.5,0,0);
        // Facts enter the same durable PREPARED reservation; no half-initialized NPC record is saved.
        var r=StoryActors.prepare(npc,STORY,ID,"resident",UUID.randomUUID(),null,false,record->NpcState.initialize(record,home));
        RecoveryBoundaryEvent.emit(player,ID,"NPC_A_PREPARED",0);
        if(!hasWitness(server,r))return r; // Keep the durable PREPARED reservation; no generation change.
        if(StoryActors.spawnPrepared(level,r,npc))RecoveryBoundaryEvent.emit(player,ID,"NPC_B_APPEARED",1);
        return r;
    }
    private static boolean clear(ServerLevel level,BlockPos p) {
        return level.hasChunkAt(p)&&level.getBlockState(p).isAir()&&level.getBlockState(p.above()).isAir()
            &&level.getFluidState(p).isEmpty()&&level.getBlockState(p.below()).isCollisionShapeFullBlock(level,p.below());
    }
    /** Read a local standing cell without requesting a chunk. Unknown is not a physical obstruction. */
    static ResidentDecision.Cell standing(ServerLevel level,BlockPos p) {
        if(level.isOutsideBuildHeight(p.below())||level.isOutsideBuildHeight(p.above()))
            return ResidentDecision.Cell.BLOCKED;
        if(level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)==null)
            return ResidentDecision.Cell.UNLOADED;
        return level.getBlockState(p).getCollisionShape(level,p).isEmpty()
            &&level.getBlockState(p.above()).getCollisionShape(level,p.above()).isEmpty()
            &&level.getFluidState(p).isEmpty()&&level.getFluidState(p.above()).isEmpty()
            &&level.getFluidState(p.below()).isEmpty()
            &&level.getBlockState(p.below()).isCollisionShapeFullBlock(level,p.below())
            ?ResidentDecision.Cell.CLEAR:ResidentDecision.Cell.BLOCKED;
    }
    /** The settled resident checks the light during the day and returns home at night. */
    static BlockPos residenceDestination(BlockPos home,long dayTime) {
        long hour=Math.floorMod(dayTime,24000);
        if(hour>=5000&&hour<7500)return home.offset(2,0,-4); // Check the approach before tending the light.
        if(hour>=7500&&hour<11000)return home.east();
        return home;
    }
    static boolean workingHours(long dayTime) {
        long hour=Math.floorMod(dayTime,24000);
        return hour>=5000&&hour<11000;
    }
    static BlockPos residenceDestination(BlockPos home,long dayTime,boolean living) {
        if(!living)return residenceDestination(home,dayTime);
        var task=YeoulRoutine.at(dayTime);
        return home.offset(task.dx,0,task.dz);
    }
    private static boolean living(ServerLevel level) {
        return level.dimension().equals(CityDistrict.KEY)&&CityDistrict.get(level).ready()&&CityDistrict.get(level).livingContent();
    }
    public static boolean interact(StoryNpc npc,ServerPlayer p) {
        if(!StoryStorage.available(p.getServer())||npc.level()!=p.level()||npc.distanceToSqr(p)>36||!p.isAlive())return false;
        var r=NarrativeData.get(p.getServer()).actors.get(STORY);
        if(r==null||!StoryActors.canonical(npc,r)||r.checkpoint.terminal())return false;
        if(!NpcState.integrity(r).isEmpty()){StoryStorage.block(p.getServer(),String.join(";",NpcState.integrity(r)));return false;}
        if(r.checkpoint.checkpoint==4) {
            if(npc.tryOrdinaryTalk(p.serverLevel().getGameTime())) {
                var network=NarrativeData.get(p.getServer()).returnNetwork();
                String key=network.stage==ReturnNetworkState.Stage.COMPLETED&&p.isShiftKeyDown()
                    ?"story.whileaway.network.aftermath"
                    :workingHours(p.serverLevel().getDayTime())?"story.whileaway.yeoul.ordinary_work":"story.whileaway.yeoul.ordinary_rest";
                var light=NpcState.home(r).offset(2,0,0);
                if(!(network.stage==ReturnNetworkState.Stage.COMPLETED&&p.isShiftKeyDown())) {
                    if(p.serverLevel().hasChunkAt(light)&&!NpcEnvironment.isReturnLight(p.serverLevel().getBlockState(light)))
                        key="story.whileaway.life.yeoul_light_changed";
                    else if(living(p.serverLevel())) {
                        var task=YeoulRoutine.at(p.serverLevel().getDayTime());
                        var home=NpcState.home(r);
                        var goal=home.offset(task.dx,0,task.dz);
                        var cell=standing(p.serverLevel(),goal);
                        var route=npc.storyNavigation().state();
                        if(cell==ResidentDecision.Cell.UNLOADED||route==NpcEnvironment.Path.CHUNK_UNAVAILABLE)
                            key="story.whileaway.life.yeoul_route_unknown";
                        else if(cell==ResidentDecision.Cell.BLOCKED||route==NpcEnvironment.Path.UNREACHABLE
                                ||route==NpcEnvironment.Path.OUT_OF_RANGE)
                            key="story.whileaway.life.yeoul_route_blocked";
                        else if(task==YeoulRoutine.Task.WORKSHOP&&p.serverLevel().hasChunkAt(home.offset(task.lookX,0,task.lookZ))
                                &&!p.serverLevel().getBlockState(home.offset(task.lookX,0,task.lookZ))
                                .is(CityDistrict.state(io.github.whileaway.core.CityLayout.Kind.TOOL_BENCH).getBlock()))
                            key="story.whileaway.life.yeoul_bench_changed";
                        else if(npc.distanceToSqr(goal.getX()+.5,goal.getY(),goal.getZ()+.5)>1.4)
                            key="story.whileaway.life.yeoul_walking";
                        else key=switch(task){
                            case MORNING_WALK -> "story.whileaway.life.yeoul_morning";
                            case APPROACH -> "story.whileaway.life.yeoul_approach";
                            case LIGHT -> "story.whileaway.yeoul.ordinary_work";
                            case WORKSHOP -> "story.whileaway.life.yeoul_tools";
                            case REST -> "story.whileaway.life.yeoul_rest";
                            case EVENING_WALK -> "story.whileaway.life.yeoul_evening";
                            case HOME -> "story.whileaway.yeoul.ordinary_rest";
                        };
                    }
                }
                p.displayClientMessage(Component.translatable(key),false);
                npc.getLookControl().setLookAt(p);
            }
            return true;
        }
        if(r.checkpoint.checkpoint!=1)return false;
        r.facts.add(NpcState.MET+p.getUUID());r.facts.add(NpcState.DIALOGUE);
        r.facts.add(NpcState.relationship("player:"+p.getUUID(),"first_conversation"));
        r.lifecycle=StoryActorRecord.Lifecycle.ACTIVE;StoryActors.tag(npc,r);
        StoryActors.checkpoint(npc,r,2,null); // Claim the line durably before presentation: no duplicate confirmation.
        p.displayClientMessage(Component.translatable("story.whileaway.yeoul.introduction"),false);
        RecoveryBoundaryEvent.emit(p,ID,"NPC_C_CONVERSATION_COMMITTED",2);return true;
    }
    public static void update(StoryNpc npc,StoryActorRecord r) {
        var level=(ServerLevel)npc.level();var server=level.getServer();
        var problems=NpcState.integrity(r);
        if(!problems.isEmpty()){StoryStorage.block(server,String.join(";",problems));npc.getNavigation().stop();return;}
        if(r.checkpoint.checkpoint==4 && ReturnNetworkEvents.update(npc,r))return;
        var home=NpcState.home(r);
        boolean living=r.checkpoint.checkpoint==4&&living(level);
        var destination=r.checkpoint.checkpoint==4?residenceDestination(home,level.getDayTime(),living):home;
        var task=living?YeoulRoutine.at(level.getDayTime()):null;
        var nearby=witness(level,npc.blockPosition());
        // No off-screen auto-failure. NPC's life may continue when loaded; event movement needs a living witness.
        if(r.checkpoint.checkpoint<4&&(nearby==null||!nearby.isAlive())){npc.storyNavigation().externalPause(npc);StoryActors.suspend(npc,r,"npc_no_witness");return;}
        boolean arrived=false;
        if(r.checkpoint.checkpoint>=2) {
            // Residence and light have fixed bindings; the daily movement target does not move them.
            var environment=NpcEnvironment.inspect(level,r.dimension,npc.blockPosition(),home);
            if(!environment.dependenciesReady()) {
                npc.storyNavigation().externalPause(npc);
                npc.storyNavigation().diagnostic(npc,r,environment);
                // Completion/relationships are never revoked by later environmental damage.
                if(r.checkpoint.checkpoint<4)StoryActors.suspend(npc,r,environment.diagnostic());
                return;
            }
            // Ordinary life may use a safe home fallback. Do not alter a player obstruction.
            if(living){
                var decision=ResidentDecision.choose(standing(level,destination),standing(level,home),
                        npc.blockPosition().distSqr(destination),npc.blockPosition().distSqr(home));
                if(decision==ResidentDecision.Action.PAUSE){npc.storyNavigation().externalPause(npc);return;}
                if(decision==ResidentDecision.Action.HOME){destination=home;task=YeoulRoutine.Task.HOME;}
            }
            var path=npc.storyNavigation().step(npc,destination);
            npc.storyNavigation().diagnostic(npc,r,environment.withPath(path));
            if(path!=NpcEnvironment.Path.AVAILABLE&&path!=NpcEnvironment.Path.ARRIVED){
                if(path!=NpcEnvironment.Path.TEMPORARY_FAILURE&&r.checkpoint.checkpoint<4)StoryActors.suspend(npc,r,environment.withPath(path).diagnostic());
                return;
            }
            arrived=path==NpcEnvironment.Path.ARRIVED;
        }
        if(r.lifecycle==StoryActorRecord.Lifecycle.SUSPENDED) {
            r.lifecycle=StoryActorRecord.Lifecycle.ACTIVE;StoryActors.tag(npc,r);
            StoryActors.checkpoint(npc,r,r.checkpoint.checkpoint,null);
        }
        if(r.checkpoint.checkpoint==1) {
            npc.getNavigation().stop();if(nearby!=null)npc.getLookControl().setLookAt(nearby);return;
        }
        if(!arrived)return;
        npc.getNavigation().stop();
        if(living) {
            // Use the actual arrived task, not a claim that a blocked destination was reached.
            var focus=home.offset(task.lookX,0,task.lookZ);
            if(level.hasChunkAt(focus))
                npc.getLookControl().setLookAt(focus.getX()+.5,focus.getY()+.5,focus.getZ()+.5);
            if(task==YeoulRoutine.Task.WORKSHOP&&level.hasChunkAt(focus)
                    &&level.getBlockState(focus).is(CityDistrict.state(io.github.whileaway.core.CityLayout.Kind.TOOL_BENCH).getBlock())
                    &&npc.tickCount%100==0)npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            if(task==YeoulRoutine.Task.LIGHT&&npc.tickCount%100==0)
                npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            return;
        }
        // Look at the light instead of delivering explanatory monologues. The object must actually exist.
        var light=home.offset(2,0,0);
        if(r.checkpoint.checkpoint<4||workingHours(level.getDayTime()))
            npc.getLookControl().setLookAt(light.getX()+.5,light.getY()+.5,light.getZ()+.5);
        else if(nearby!=null&&npc.distanceToSqr(nearby)<64)npc.getLookControl().setLookAt(nearby);
        if(r.checkpoint.checkpoint==2) {
            if(!NpcEnvironment.isReturnLight(level.getBlockState(light)))return;
            r.facts.add(NpcState.ARRIVED);r.facts.add(NpcState.OBSERVED);
            StoryActors.checkpoint(npc,r,3,null);
            if(nearby!=null)RecoveryBoundaryEvent.emit(nearby,ID,"NPC_D_BEFORE_COMPLETE",3);
            return;
        }
        if(r.checkpoint.checkpoint==3) {
            NpcState.settle(r);r.facts.add(NpcState.LINK);
            for(var fact:List.copyOf(r.facts))if(fact.startsWith(NpcState.MET))
                r.facts.add(NpcState.relationship("player:"+fact.substring(NpcState.MET.length()),"shared_return_light"));
            StoryActors.checkpoint(npc,r,4,null); // Facts + connection receipt + ongoing residence in ONE story commit.
            if(nearby!=null) {
                RecoveryBoundaryEvent.emit(nearby,ID,"NPC_E_AFTER_COMPLETE",4);
                nearby.displayClientMessage(Component.translatable("story.whileaway.yeoul.settled"),false);
            }
        }
    }
    @SubscribeEvent public void tick(ServerTickEvent.Post event) {
        var server=event.getServer();if(server.getTickCount()%40!=0||!StoryStorage.available(server))return;
        if(NarrativeData.get(server).actors.containsKey(STORY))return;
        var level=server.getLevel(CityDistrict.KEY);if(level==null||!CityDistrict.get(level).ready())return;
        for(var p:level.players())if(p.isAlive()&&!p.isSpectator()&&p.blockPosition().distSqr(CityDistrict.ARRIVAL)<144) {
            begin(p,CityDistrict.ARRIVAL.offset(2,0,0),CityDistrict.RETURN_LIGHT.offset(-2,0,0));break;
        }
    }
}
