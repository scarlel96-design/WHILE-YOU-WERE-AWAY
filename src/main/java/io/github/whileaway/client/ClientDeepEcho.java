package io.github.whileaway.client;

import com.mojang.math.Axis;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.DeepEchoPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.DeepEchoSpace;
import io.github.whileaway.core.DeepEchoLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Three loose fragments rise against gravity in an existing rock alcove. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientDeepEcho {
    private static ClientLevel world;
    private static BlockPos origin;
    private static int turns,age;
    private ClientDeepEcho(){}
    private static void clear(){world=null;origin=null;age=0;}
    public static void receive(DeepEchoPayload packet){
        if(!packet.active()){
            if(origin!=null&&origin.equals(packet.origin())&&turns==packet.turns())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||packet.turns()<0||packet.turns()>3
                ||!ClientConfig.DEEP_ECHO_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=packet.origin();turns=packet.turns();age=0;
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        if(world==null||world!=mc.level||origin==null||mc.player==null
                ||!world.dimension().equals(Level.OVERWORLD)||!mc.player.isAlive()
                ||mc.player.isCreative()||mc.player.isSpectator()||mc.player.isSleeping()
                ||mc.screen!=null||mc.isPaused()||ClientScene.active()
                ||!ClientConfig.DEEP_ECHO_SPATIAL_EFFECTS.get())return false;
        var p=mc.player.blockPosition();
        double distance=origin.distSqr(p);
        return distance>=9&&distance<=144
                &&DeepEchoSpace.observer(world,p,world::hasChunkAt)
                &&DeepEchoSpace.clear(world,origin,turns,world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=DeepEchoLogic.VISUAL))clear();
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(world==null||event.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();
        if(!eligible(mc)){clear();return;}
        var pose=event.getPoseStack();
        if(pose==null)return;
        var camera=event.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();
        pose.pushPose();
        try{
            pose.translate(origin.getX()+.5-camera.x,origin.getY()-camera.y,origin.getZ()+.5-camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-90f*turns));
            for(int i=0;i<3;i++){
                float size=.24f+.03f*i;
                double y=DeepEchoLogic.height(age,i);
                pose.pushPose();
                try{
                    pose.translate(i-1-size/2.0,y,.15-size/2.0);
                    pose.scale(size,size,size);
                    mc.getBlockRenderer().renderSingleBlock(Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                            pose,buffers,LightTexture.pack(5,2),OverlayTexture.NO_OVERLAY);
                }finally{pose.popPose();}
            }
        }finally{pose.popPose();}
        buffers.endBatch();
    }
}
