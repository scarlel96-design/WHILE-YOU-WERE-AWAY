package io.github.whileaway.client;

import com.mojang.math.Axis;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.ShadowTracePayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.AnnexObservation;
import io.github.whileaway.content.ShadowTraceSpace;
import io.github.whileaway.core.ShadowTraceLogic;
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

/** Thin wall-local shadow, not an actor, light-source change or collision. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientShadowTrace {
    private static ClientLevel world;
    private static AnnexObservation.Site site;
    private static long token=-1;
    private static int age;
    private static void clear(){world=null;site=null;token=-1;age=0;}
    public static void receive(ShadowTracePayload p){
        if(!p.active()){
            if(site!=null&&site.origin().equals(p.origin())&&site.turns()==p.turns()&&token==p.token())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||p.turns()<0||p.turns()>3||p.token()<0
                ||!ClientConfig.WALL_TRACE_SPATIAL_EFFECTS.get())return;
        world=mc.level;site=new AnnexObservation.Site(p.origin(),p.turns());token=p.token();age=0;
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        return world!=null&&world==mc.level&&site!=null&&mc.player!=null&&mc.player.isAlive()
                &&world.dimension().equals(Level.OVERWORLD)&&!mc.player.isCreative()&&!mc.player.isSpectator()
                &&!mc.player.isSleeping()&&mc.screen==null&&!mc.isPaused()&&!ClientScene.active()
                &&mc.options.getCameraType().isFirstPerson()&&ClientConfig.WALL_TRACE_SPATIAL_EFFECTS.get()
                &&site.inCorridor(mc.player.blockPosition())&&ShadowTraceSpace.clear(world,site,world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=ShadowTraceLogic.VISIBLE))clear();
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(world==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();if(!eligible(mc)){clear();return;}
        var pose=e.getPoseStack();if(pose==null)return;
        var cam=e.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();
        var base=ShadowTraceSpace.base(site);
        pose.pushPose();
        try{
            pose.translate(base.getX()+.5-cam.x,base.getY()-cam.y,base.getZ()+.5-cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(-90f*site.turns()));
            // Offset 0.02 inside the booth from the actual wall. All pieces are flat.
            double[][] parts={{.48,-.70,-.32,.012,.76,.23},{.48,-.70,.08,.012,.72,.22},
                    {.48,.02,-.35,.012,.95,.68},{.48,.87,-.20,.012,.48,.38},
                    {.48,.08,-.57,.012,.88,.20},{.48,-.02,.36,.012,.96,.18}};
            for(var part:parts){
                pose.pushPose();
                try{
                    pose.translate(part[0],part[1],part[2]);
                    pose.scale((float)part[3],(float)part[4],(float)part[5]);
                    mc.getBlockRenderer().renderSingleBlock(Blocks.GRAY_CONCRETE.defaultBlockState(),pose,buffers,
                            LightTexture.pack(8,8),OverlayTexture.NO_OVERLAY);
                }finally{pose.popPose();}
            }
        }finally{pose.popPose();}
        buffers.endBatch();
    }
}
