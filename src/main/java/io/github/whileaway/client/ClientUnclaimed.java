package io.github.whileaway.client;

import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.UnclaimedPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.core.UnclaimedLogic;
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

/** Recessed wooden case and unmarked label. Render only, without collision. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientUnclaimed {
    private static ClientLevel world;
    private static BlockPos origin;
    private static int turns,age;
    private static long token=-1;
    private static void clear(){world=null;origin=null;age=0;token=-1;}
    private static BlockPos parcel(){return HorizonGeometry.at(origin,turns,6,1,6);}
    public static void receive(UnclaimedPayload packet){
        if(!packet.active()){
            if(origin!=null&&origin.equals(packet.origin())&&turns==packet.turns()&&token==packet.token())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||packet.turns()<0||packet.turns()>3||packet.token()<0
                ||!ClientConfig.UNCLAIMED_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=packet.origin();turns=packet.turns();token=packet.token();age=0;
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        if(world==null||world!=mc.level||origin==null||mc.player==null||!mc.player.isAlive()
                ||!world.dimension().equals(Level.OVERWORLD)||mc.player.isCreative()||mc.player.isSpectator()
                ||mc.player.isSleeping()||mc.screen!=null||mc.isPaused()||ClientScene.active()
                ||!ClientConfig.UNCLAIMED_SPATIAL_EFFECTS.get())return false;
        var p=parcel();
        return p.distSqr(mc.player.blockPosition())<=81&&world.hasChunkAt(p)
                &&world.getBlockState(p.below()).is(Blocks.POLISHED_ANDESITE)
                &&world.getBlockState(p).isAir()&&world.getBlockState(p.above()).isAir();
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=UnclaimedLogic.VISIBLE))clear();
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
        var camera=e.getCamera().getPosition();var b=mc.renderBuffers().bufferSource();var at=parcel();
        p.pushPose();
        try{
            p.translate(at.getX()+.5-camera.x,at.getY()-camera.y,at.getZ()+.5-camera.z);
            p.mulPose(Axis.YP.rotationDegrees(-90f*turns));
            part(mc,p,b,Blocks.DARK_OAK_PLANKS,-.37,.04,-.27,.74f,.39f,.54f);
            part(mc,p,b,Blocks.BLACK_CONCRETE,-.38,.43,-.28,.76f,.035f,.56f);
            part(mc,p,b,Blocks.SPRUCE_PLANKS,-.39,.465,-.29,.78f,.14f,.58f);
            for(double x:new double[]{-.31,.23}){
                part(mc,p,b,Blocks.WEATHERED_COPPER,x,.03,-.29,.08f,.59f,.025f);
                part(mc,p,b,Blocks.WEATHERED_COPPER,x,.605,-.29,.08f,.025f,.58f);
                part(mc,p,b,Blocks.WEATHERED_COPPER,x,.03,.265,.08f,.59f,.025f);
            }
            part(mc,p,b,Blocks.OXIDIZED_COPPER,-.07,.35,-.305,.14f,.14f,.04f);
            part(mc,p,b,Blocks.BONE_BLOCK,.03,.635,-.12,.25f,.018f,.17f);
            part(mc,p,b,Blocks.BROWN_TERRACOTTA,.08,.655,-.08,.14f,.006f,.025f);
        }finally{p.popPose();}
        b.endBatch();
    }
}
