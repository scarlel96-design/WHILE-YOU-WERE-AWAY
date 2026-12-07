package io.github.whileaway.client;

import com.mojang.math.Axis;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.SupperEchoPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.KitchenObservation;
import io.github.whileaway.content.SupperEchoSpace;
import io.github.whileaway.core.SupperEchoLogic;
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

/** Twelve nonphysical place-setting proxies on six actual table slabs. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientSupperEcho {
    private static ClientLevel world;
    private static KitchenObservation.Site site;
    private static long token=-1;
    private static int age;
    private static void clear(){world=null;site=null;token=-1;age=0;}
    public static void receive(SupperEchoPayload p){
        if(!p.active()){
            if(site!=null&&site.origin().equals(p.origin())&&site.turns()==p.turns()&&token==p.token())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||p.turns()<0||p.turns()>3||p.token()<0
                ||!ClientConfig.SUPPER_SPATIAL_EFFECTS.get())return;
        world=mc.level;site=new KitchenObservation.Site(p.origin(),p.turns());token=p.token();age=0;
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        return world!=null&&world==mc.level&&site!=null&&mc.player!=null&&mc.player.isAlive()
                &&world.dimension().equals(Level.OVERWORLD)&&!mc.player.isCreative()&&!mc.player.isSpectator()
                &&!mc.player.isSleeping()&&mc.screen==null&&!mc.isPaused()&&!ClientScene.active()
                &&ClientConfig.SUPPER_SPATIAL_EFFECTS.get()
                &&SupperEchoSpace.inRoom(site,mc.player.blockPosition())
                &&SupperEchoSpace.clear(world,site,world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=SupperEchoLogic.CLOSE-SupperEchoLogic.SHOW))clear();
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(world==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();if(!eligible(mc)){clear();return;}
        var pose=e.getPoseStack();if(pose==null)return;
        var cam=e.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();
        for(int x:new int[]{3,11})for(int z=8;z<=10;z++){
            var at=site.at(x,2,z);
            pose.pushPose();
            try{
                pose.translate(at.getX()+.5-cam.x,at.getY()+.502-cam.y,at.getZ()+.5-cam.z);
                pose.mulPose(Axis.YP.rotationDegrees(-90f*site.turns()));
                for(double side:new double[]{-.25,.25}){
                    // Pale ceramic base, dark rim, and shallow recessed center.
                    double[][] parts={{side-.19,0,-.19,.38,.035,.38},
                            {side-.19,.035,-.19,.38,.045,.045},{side-.19,.035,.145,.38,.045,.045},
                            {side-.19,.035,-.145,.045,.045,.29},{side+.145,.035,-.145,.045,.045,.29}};
                    for(int i=0;i<parts.length;i++){
                        var v=parts[i];pose.pushPose();
                        try{
                            pose.translate(v[0],v[1],v[2]);pose.scale((float)v[3],(float)v[4],(float)v[5]);
                            mc.getBlockRenderer().renderSingleBlock((i==0?Blocks.WHITE_TERRACOTTA:Blocks.LIGHT_GRAY_TERRACOTTA).defaultBlockState(),
                                    pose,buffers,LightTexture.pack(8,8),OverlayTexture.NO_OVERLAY);
                        }finally{pose.popPose();}
                    }
                }
            }finally{pose.popPose();}
        }
        buffers.endBatch();
    }
}
