package io.github.whileaway.client;

import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.ForestEchoPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.ForestEchoSpace;
import io.github.whileaway.core.ForestEchoLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Render an asymmetric, nonphysical silhouette at the woodland gap. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientForestEcho {
    private static ClientLevel world;
    private static BlockPos origin;
    private static int turns,age;
    private static long token=-1;
    private static void clear(){world=null;origin=null;age=0;token=-1;}
    public static void receive(ForestEchoPayload packet){
        if(!packet.active()){
            if(origin!=null&&origin.equals(packet.origin())&&turns==packet.turns()&&token==packet.token())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||packet.turns()<0||packet.turns()>3||packet.token()<0
                ||!ClientConfig.FOREST_ECHO_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=packet.origin();turns=packet.turns();token=packet.token();age=0;
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        if(world==null||world!=mc.level||origin==null||mc.player==null||!mc.player.isAlive()
                ||!world.dimension().equals(Level.OVERWORLD)||mc.player.isCreative()||mc.player.isSpectator()
                ||mc.player.isSleeping()||mc.screen!=null||mc.isPaused()||ClientScene.active()
                ||!ClientConfig.FOREST_ECHO_SPATIAL_EFFECTS.get())return false;
        return origin.distSqr(mc.player.blockPosition())<=256
                &&ForestEchoSpace.clear(world,origin,turns,world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=(ForestEchoLogic.HIDE-ForestEchoLogic.APPEAR)))clear();
    }
    private static void part(Minecraft mc,PoseStack p,MultiBufferSource b,Block block,
            double x,double y,double z,float w,float h,float d){
        p.pushPose();
        try{
            p.translate(x,y,z);p.scale(w,h,d);
            mc.getBlockRenderer().renderSingleBlock(block.defaultBlockState(),p,b,LightTexture.pack(6,6),OverlayTexture.NO_OVERLAY);
        }finally{p.popPose();}
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(world==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();if(!eligible(mc)){clear();return;}
        var p=e.getPoseStack();if(p==null)return;
        var camera=e.getCamera().getPosition();var b=mc.renderBuffers().bufferSource();var at=origin;
        p.pushPose();
        try{
            p.translate(at.getX()+.5-camera.x,at.getY()-camera.y,at.getZ()+.5-camera.z);
            p.mulPose(Axis.YP.rotationDegrees(-90f*turns));
            double slide=-.72+1.44*Math.clamp(age/(double)(ForestEchoLogic.HIDE-ForestEchoLogic.APPEAR),0,1);
            p.translate(slide,0,0);
            double sway=.06*Math.sin(age*.31);
            part(mc,p,b,Blocks.BLACK_CONCRETE,-.18,.82,-.14,.36f,1.22f,.28f);
            part(mc,p,b,Blocks.GRAY_CONCRETE,-.15,1.40,-.155,.30f,.45f,.035f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,-.24,1.95,-.12,.43f,.26f,.24f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,-.11,2.21,-.11,.25f,.48f,.25f);
            part(mc,p,b,Blocks.GRAY_CONCRETE,.01,2.28,-.12,.08f,.20f,.025f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,-.21,0,-.09+sway,.14f,.94f,.18f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,.07,0,-.09-sway,.13f,.95f,.18f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,-.40,.87,-.07,.15f,1.16f,.16f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,.24,.63,-.06,.13f,1.36f,.15f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,-.43,.71,-.07,.12f,.22f,.13f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,.26,.48,-.06,.10f,.21f,.12f);
        }finally{p.popPose();}
        b.endBatch();
    }
}
