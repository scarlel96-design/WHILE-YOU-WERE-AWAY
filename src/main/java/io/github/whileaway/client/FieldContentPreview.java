package io.github.whileaway.client;

import io.github.whileaway.*;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.entity.Listener;
import io.github.whileaway.entity.Umbra;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Opt-in screenshot fixture. It never opens an existing world or proves natural play. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class FieldContentPreview {
    private static final String[] STRUCTURES={"repeated_waiting_hall","observation_annex","return_shelter"};
    private static final String[] SHOTS={"hall-exterior.png","hall-interior.png",
            "annex-exterior.png","annex-interior.png","shelter-exterior.png","shelter-interior.png",
            "horizon-active.png","horizon-trace.png","listener-warning.png",
            "excavation-interior.png","umbra-warning.png"};
    private static final int FLOOR=220;
    private static final BlockPos HORIZON=new BlockPos(0,FLOOR+1,80);
    private static final BlockPos CAVE=new BlockPos(328,-23,88);
    private record Camera(double x,double y,double z,float yaw,float pitch){}
    private static volatile boolean queued,done;
    private static boolean started,captured,cueRequested;
    private static volatile Camera camera;
    private static volatile UUID listenerId,umbraId;
    private static int listenerVisibleTicks;
    private static volatile int stage;
    private static int ticks,settled;
    private static Path evidence;
    private static String id;
    private FieldContentPreview(){}

    private static void check(boolean ok,String reason){
        if(!ok)throw new IllegalStateException(reason);
    }
    private static void note(String line) throws Exception {
        Files.writeString(evidence.resolve("preview.txt"),line+"\n",
                StandardOpenOption.CREATE,StandardOpenOption.APPEND);
    }
    private static void fail(Minecraft mc,Exception ex){
        done=true;
        ex.printStackTrace();
        try{if(evidence!=null)note("FAIL "+ex);}catch(Exception ignored){}
        mc.execute(mc::stop);
    }
    private static void start(Minecraft mc) throws Exception {
        id=System.getProperty("whileaway.fieldPreviewId","");
        check(id.matches("[0-9]{8}-[0-9]{6}"),"invalid preview invocation");
        var profile=Path.of(System.getProperty("whileaway.fieldPreviewDirectory","")).toRealPath();
        check(mc.gameDirectory.toPath().toRealPath().equals(profile),"unexpected client profile");
        var marker=profile.resolve(".field-preview");
        check(Files.isRegularFile(marker)&&Files.readString(marker).trim().equals(id),"missing invocation marker");
        var saves=profile.resolve("saves");
        if(Files.exists(saves)){
            try(var children=Files.list(saves)){check(children.findAny().isEmpty(),"existing saved world");}
        }
        evidence=Path.of(System.getProperty("whileaway.evidence","")).toRealPath();
        check(!Files.exists(evidence.resolve("preview.txt")),"existing capture evidence");
        note(ClientTestEnvironment.verify(evidence,"field-preview"));
        Files.delete(marker);
        var rules=new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);
        mc.createWorldOpenFlows().createFreshLevel("field-preview-"+id,
                new LevelSettings("WWA isolated field screenshot fixture",GameType.CREATIVE,
                        false,Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT),
                new WorldOptions(1482L,false,false),WorldPresets::createNormalWorldDimensions,new TitleScreen());
    }

    private static void move(ServerPlayer p,Camera c){
        check(p.teleportTo(p.serverLevel(),c.x(),c.y(),c.z(),Set.of(),c.yaw(),c.pitch()),"camera teleport rejected");
    }
    private static void place(ServerLevel l,String name,BlockPos origin,int width,int depth){
        for(int x=origin.getX()>>4;x<=(origin.getX()+width-1)>>4;x++)
            for(int z=origin.getZ()>>4;z<=(origin.getZ()+depth-1)>>4;z++)l.getChunk(x,z);
        var template=l.getStructureManager().get(WhileAway.id(name)).orElseThrow();
        check(template.placeInWorld(l,origin,origin,new StructurePlaceSettings(),l.getRandom(),3),
                "structure placement failed "+name);
    }
    private static void setupShot(ServerPlayer p,int shot) throws Exception {
        var level=p.serverLevel();
        check(level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD),"wrong fixture dimension");
        level.setDayTime(11000);
        if(shot<6){
            int index=shot/2;
            int width=new int[]{15,13,9}[index],depth=new int[]{19,15,11}[index];
            var origin=new BlockPos(index*64,FLOOR,0);
            if(shot%2==0)place(level,STRUCTURES[index],origin,width,depth);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying=true;p.onUpdateAbilities();
            var c=shot%2==0
                    ?new Camera(origin.getX()-12,FLOOR+7,depth/2.0,-90,18)
                    :new Camera(origin.getX()+width/2.0,FLOOR+1.02,1.5,0,0);
            move(p,c);camera=c;
        }else if(shot<8){
            if(shot==6){
                // Dedicated disposable world only. No player-world placement.
                for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
                    level.setBlock(HORIZON.offset(x,-1,z),Blocks.STONE.defaultBlockState(),3);
            }
            var c=new Camera(HORIZON.getX()+.5,HORIZON.getY(),HORIZON.getZ()+.5,0,-25);
            move(p,c);
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().flying=false;p.onUpdateAbilities();
            camera=c;
        }
        if(shot==8){
            // Isolated fixture platform only. Do not alter a normal player world.
            level.setDayTime(14000);
            for(int x=-3;x<=3;x++)for(int z=-3;z<=9;z++)
                level.setBlock(HORIZON.offset(x,-1,z),Blocks.STONE.defaultBlockState(),3);
            var c=new Camera(HORIZON.getX()+.5,HORIZON.getY(),HORIZON.getZ()+.5,0,4);
            move(p,c);p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().flying=false;p.onUpdateAbilities();camera=c;
        }
        if(shot==9){
            var origin=new BlockPos(256,-24,0);
            place(level,"abandoned_excavation",origin,9,11);
            p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
            var c=new Camera(origin.getX()+4.5,origin.getY()+1.02,origin.getZ()+1.5,0,0);
            move(p,c);camera=c;
        }
        if(shot==10){
            // Disposable cave fixture only; never modify an existing world.
            for(int x=-3;x<=3;x++)for(int z=-2;z<=10;z++)for(int y=-1;y<=3;y++){
                boolean shell=x==-3||x==3||z==-2||z==10||y==-1||y==3;
                level.setBlock(CAVE.offset(x,y,z),shell?Blocks.DEEPSLATE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
            }
            level.setBlock(CAVE.offset(-2,0,5),Blocks.SOUL_LANTERN.defaultBlockState(),3);
            p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
            var c=new Camera(CAVE.getX()+.5,CAVE.getY(),CAVE.getZ()+.5,0,0);
            move(p,c);p.setGameMode(GameType.SURVIVAL);p.getAbilities().flying=false;p.onUpdateAbilities();camera=c;
        }
        note("FIXTURE shot="+SHOTS[shot]+" camera="+camera);
    }

    private static void requestCue(ServerPlayer p,int shot){
        var level=p.serverLevel();
        if(shot==8){
            var at=HORIZON.offset(0,0,6);
            check(ListenerEvents.eligible(p,null)&&HorizonEvents.outsideFacilities(p),"listener fixture context");
            check(ListenerEvents.safeFootprint(level,at),"listener fixture footprint");
            var mob=WhileAway.LISTENER.get().create(level);
            check(mob!=null,"listener fixture entity");
            mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,180,0);
            check(level.noCollision(mob)&&level.isUnobstructed(mob)&&mob.hasLineOfSight(p),"listener fixture placement");
            mob.bind(p,p.blockPosition());
            check(EncounterCoordinator.reserve(p,Kind.LISTENER),"listener fixture reservation");
            check(level.addFreshEntity(mob),"listener fixture spawn");
            listenerId=mob.getUUID();
            return;
        }
        if(shot==10){
            var at=CAVE.offset(0,0,6);
            check(UmbraEvents.eligible(p,null)&&HorizonEvents.outsideFacilities(p),"umbra fixture context");
            check(UmbraEvents.safeGround(level,at),"umbra fixture ground");
            check(UmbraEvents.light(level,p.blockPosition())<io.github.whileaway.core.UmbraLogic.BRIGHT
                    &&UmbraEvents.light(level,at)<io.github.whileaway.core.UmbraLogic.BRIGHT,"umbra fixture brightness");
            var mob=WhileAway.UMBRA.get().create(level);
            check(mob!=null,"umbra fixture entity");
            mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,180,0);
            check(level.noCollision(mob)&&level.isUnobstructed(mob)&&mob.hasLineOfSight(p),"umbra fixture placement");
            mob.bind(p,p.blockPosition());
            check(EncounterCoordinator.reserve(p,Kind.UMBRA),"umbra fixture reservation");
            check(level.addFreshEntity(mob),"umbra fixture spawn");
            umbraId=mob.getUUID();
            return;
        }
        check(HorizonGeometry.clear(level,HORIZON,0,
                pos->level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null),
                "sky volume not ready for screenshot");
        // Direct presentation fixture, not evidence of the normal notebook offer.
        if(shot==6)PacketDistributor.sendToPlayer(p,new HorizonPayload(HORIZON,0,true));
        else PacketDistributor.sendToPlayer(p,new HorizonTracePayload(HORIZON,0));
    }
    private static boolean pngReady(Path path) throws Exception {
        if(!Files.isRegularFile(path)||Files.size(path)<32)return false;
        try(var input=Files.newInputStream(path)){
            if(!java.util.Arrays.equals(input.readNBytes(8),
                    new byte[]{(byte)137,80,78,71,13,10,26,10}))return false;
        }
        try{
            var png=javax.imageio.ImageIO.read(path.toFile());
            return png!=null&&png.getWidth()>0&&png.getHeight()>0;
        }catch(java.io.IOException incomplete){return false;}
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("whileaway.fieldPreview")||done)return;
        var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen instanceof TitleScreen){
                started=true;start(mc);return;
            }
            if(!started)return;
            if(++ticks>7200)throw new IllegalStateException("preview timeout stage="+stage);
            var server=mc.getSingleplayerServer();
            if(mc.player==null||server==null)return;
            UUID owner=mc.player.getUUID();
            if(stage>=SHOTS.length){
                done=true;
                note("PASS SCRIPTED_REAL_CLIENT_CAPTURE 11 PNG files; not natural gameplay or human quality approval");
                server.execute(()->{
                    server.saveEverything(true,true,true);
                    server.halt(false);mc.execute(mc::stop);
                });return;
            }
            if(camera==null){
                if(queued)return;
                queued=true;int shot=stage;
                server.execute(()->{
                    try{
                        var p=server.getPlayerList().getPlayer(owner);
                        if(p==null||!StoryStorage.available(server))return;
                        if(shot==0){
                            var data=NarrativeData.get(server);var entry=data.entry(owner);
                            for(int i=0;i<32&&entry.openingStage!=OpeningStage.COMPLETED;i++)
                                data.commitOpening(owner,entry.openingStage,p.blockPosition(),0,0,server.registryAccess());
                            check(entry.openingStage==OpeningStage.COMPLETED,"fixture opening state not completed");
                        }
                        setupShot(p,shot);
                    }catch(Exception ex){fail(mc,ex);}finally{queued=false;}
                });return;
            }
            if(mc.screen!=null||mc.isPaused()||mc.player.distanceToSqr(camera.x(),camera.y(),camera.z())>1
                    ||!mc.level.hasChunkAt(mc.player.blockPosition()))return;
            settled++;
            if(stage>=6&&stage!=9&&!cueRequested){
                // Wait for both client and server to settle, then request one actual S2C cue.
                if(settled<(stage==10?500:80)||queued)return;
                queued=true;cueRequested=true;int shot=stage;
                server.execute(()->{
                    try{
                        var p=server.getPlayerList().getPlayer(owner);
                        check(p!=null,"missing fixture player");requestCue(p,shot);
                    }catch(Exception ex){fail(mc,ex);}finally{queued=false;}
                });return;
            }
            if(!captured){
                if((stage<6||stage==9)&&settled<80)return;
                if((stage==6||stage==7)&&(!ClientHorizonEvent.renderedForPreview(stage==7)
                        ||(stage==6&&ClientHorizonEvent.previewAge()<60)))return;
                if(stage==8){
                    if(listenerId==null||mc.level.getEntitiesOfClass(Listener.class,
                            mc.player.getBoundingBox().inflate(12),mob->listenerId.equals(mob.getUUID())&&mob.isAlive()&&mob.warningPose()).isEmpty()){
                        listenerVisibleTicks=0;return;
                    }
                    if(++listenerVisibleTicks<5)return;
                }
                if(stage==10){
                    if(umbraId==null||mc.level.getEntitiesOfClass(Umbra.class,
                            mc.player.getBoundingBox().inflate(12),mob->umbraId.equals(mob.getUUID())&&mob.isAlive()&&mob.warningPose()).isEmpty()){
                        listenerVisibleTicks=0;return;
                    }
                    if(++listenerVisibleTicks<5)return;
                }
                Screenshot.grab(evidence.toFile(),SHOTS[stage],mc.getMainRenderTarget(),c->{});
                captured=true;return;
            }
            if(!pngReady(evidence.resolve("screenshots").resolve(SHOTS[stage])))return;
            if(stage==6&&ClientHorizonEvent.previewAge()>=0)return;
            note("CAPTURED "+SHOTS[stage]);
            stage++;settled=0;captured=false;cueRequested=false;listenerVisibleTicks=0;camera=null;
        }catch(Exception ex){fail(mc,ex);}
    }
}
