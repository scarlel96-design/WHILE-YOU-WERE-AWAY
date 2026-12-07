package io.github.whileaway.client;

import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.HomeEchoPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.HomeEchoSpace;
import io.github.whileaway.content.ThresholdSpace;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import io.github.whileaway.core.HomeEchoLogic;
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

/** Draw a displaced copy of the actual closed doorway. No collision or block updates. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientHomeEcho {
    private static ClientLevel world;
    private static BlockPos origin;
    private static int turns,age;
    private static ThresholdSpace.Door door;
    private static long token=-1;
    private static void clear(){world=null;origin=null;door=null;age=0;token=-1;}
    public static void receive(HomeEchoPayload packet){
        if(!packet.active()){
            if(origin!=null&&origin.equals(packet.origin())&&turns==packet.turns()&&token==packet.token())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||packet.turns()<0||packet.turns()>3||packet.token()<0
                ||!ClientConfig.HOME_ECHO_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=packet.origin();turns=packet.turns();token=packet.token();age=0;
        door=ThresholdSpace.inspect(world,origin,mc.player.blockPosition(),world::hasChunkAt);
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        if(world==null||world!=mc.level||origin==null||mc.player==null||!mc.player.isAlive()
                ||!world.dimension().equals(Level.OVERWORLD)||mc.player.isCreative()||mc.player.isSpectator()
                ||mc.player.isSleeping()||mc.screen!=null||mc.isPaused()||ClientScene.active()
                ||!ClientConfig.HOME_ECHO_SPATIAL_EFFECTS.get())return false;
        return door!=null&&door.inside()==Direction.from2DDataValue(turns)
                &&origin.distSqr(mc.player.blockPosition())<=25
                &&HomeEchoSpace.clear(world,door,mc.player.blockPosition(),world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=(HomeEchoLogic.HIDE-HomeEchoLogic.APPEAR)))clear();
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
        var camera=e.getCamera().getPosition();var b=mc.renderBuffers().bufferSource();var at=HomeEchoSpace.replica(door);
        p.pushPose();
        try{
            p.translate(at.getX()-camera.x,at.getY()-camera.y,at.getZ()-camera.z);
            var lower=door.state();
            mc.getBlockRenderer().renderSingleBlock(lower,p,b,LightTexture.pack(5,5),OverlayTexture.NO_OVERLAY);
            p.pushPose();
            try{
                p.translate(0,1,0);
                mc.getBlockRenderer().renderSingleBlock(lower.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),
                        p,b,LightTexture.pack(5,5),OverlayTexture.NO_OVERLAY);
            }finally{p.popPose();}
        }finally{p.popPose();}
        b.endBatch();
    }
}
