package io.github.whileaway.client;

import com.mojang.math.Axis;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.TransferEchoPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.TransferObservation;
import io.github.whileaway.content.TransferEchoSpace;
import io.github.whileaway.core.TransferEchoLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Three thin blank paper proxies; the center sheet rises then falls. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientTransferEcho {
    private static ClientLevel world;
    private static TransferObservation.Site site;
    private static long token=-1;
    private static int age,phase,phaseAge;
    private static void clear(){world=null;site=null;token=-1;age=0;phase=0;phaseAge=0;}
    public static void receive(TransferEchoPayload p){
        boolean same=site!=null&&site.origin().equals(p.origin())&&site.turns()==p.turns()&&token==p.token();
        if(p.phase()==0){if(same)clear();return;}
        if(same){
            if(TransferEchoLogic.accepts(phase,p.phase())){phase=p.phase();phaseAge=0;}
            else clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||p.phase()!=1||p.turns()<0||p.turns()>3||p.token()<0||mc.level==null||mc.player==null
                ||!ClientConfig.TRANSFER_SPATIAL_EFFECTS.get())return;
        world=mc.level;site=new TransferObservation.Site(p.origin(),p.turns());token=p.token();phase=1;age=0;phaseAge=0;
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        return world!=null&&world==mc.level&&site!=null&&mc.player!=null&&mc.player.isAlive()
                &&world.dimension().equals(Level.OVERWORLD)&&!mc.player.isCreative()&&!mc.player.isSpectator()
                &&!mc.player.isSleeping()&&mc.screen==null&&!mc.isPaused()&&!ClientScene.active()
                &&ClientConfig.TRANSFER_SPATIAL_EFFECTS.get()
                &&TransferEchoSpace.inRoom(site,mc.player.blockPosition())
                &&TransferEchoSpace.clear(world,site,world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world==null)return;
        if(!eligible(Minecraft.getInstance())||++age>=TransferEchoLogic.HIDE-TransferEchoLogic.SHOW){clear();return;}
        phaseAge++;
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(world==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();if(!eligible(mc)){clear();return;}
        var pose=e.getPoseStack();if(pose==null)return;
        var cam=e.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();
        for(int z=3;z<=5;z++){
            var at=site.at(11,1,z);
            pose.pushPose();
            try{
                pose.translate(at.getX()+.5-cam.x,at.getY()+1.003-cam.y,at.getZ()+.5-cam.z);
                pose.mulPose(Axis.YP.rotationDegrees(-90f*site.turns()+(z-4)*8f));
                // Pivot at the near edge. No part of the rising sheet enters the counter.
                pose.translate(-.27,0,-.35);
                if(z==4){
                    float t=Math.min(1f,phaseAge/20f);
                    float angle=phase==2?78f*t:phase==3?78f*(1-t):0;
                    pose.mulPose(Axis.XP.rotationDegrees(-angle));
                }
                pose.scale(.54f,.012f,.70f);
                mc.getBlockRenderer().renderSingleBlock(Blocks.WHITE_CONCRETE.defaultBlockState(),
                        pose,buffers,LightTexture.pack(8,8),OverlayTexture.NO_OVERLAY);
            }finally{pose.popPose();}
        }
        buffers.endBatch();
    }
}
