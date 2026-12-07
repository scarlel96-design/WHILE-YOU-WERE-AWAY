package io.github.whileaway.client;

import io.github.whileaway.ClientConfig;
import io.github.whileaway.HallEchoPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.core.HallEchoLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draw only temporary overhead tiles. Never set a block or spawn an entity. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientHallEcho {
    private static ClientLevel world;
    private static BlockPos center;
    private static boolean longZ;
    private static int age;

    private static void clear() { world=null; center=null; age=0; }

    public static void receive(HallEchoPayload payload) {
        if (!payload.active()) { clear(); return; }
        var mc=Minecraft.getInstance();
        clear();
        if (mc.level==null || mc.player==null || !ClientConfig.HALL_SPATIAL_EFFECTS.get()) return;
        world=mc.level;
        center=payload.center();
        longZ=payload.longZ();
        if (!eligible(mc)) clear();
    }

    private static boolean eligible(Minecraft mc) {
        if (world==null || mc.level!=world || center==null || mc.player==null
                || !mc.player.isAlive() || mc.player.isSpectator() || mc.player.isCreative()
                || mc.screen!=null || mc.isPaused() || ClientScene.active()
                || !ClientConfig.HALL_SPATIAL_EFFECTS.get()) return false;
        var p=mc.player.blockPosition();
        int across=longZ?p.getX()-center.getX():p.getZ()-center.getZ();
        int along=longZ?p.getZ()-center.getZ():p.getX()-center.getX();
        int y=p.getY()-center.getY();
        return Math.abs(across)<=6 && Math.abs(along)<7 && y>=1 && y<=3
                && world.hasChunkAt(center);
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (world==null) return;
        if (!eligible(Minecraft.getInstance()) || ++age>=HallEchoLogic.ACTIVE_TICKS) clear();
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || world==null) return;
        var mc=Minecraft.getInstance();
        if (!eligible(mc)) { clear(); return; }
        var pose=event.getPoseStack();
        if (pose==null) return;
        var camera=event.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();
        double height=HallEchoLogic.tileHeight(age);
        for(int offset=-1;offset<=1;offset++) {
            var p=longZ?center.offset(offset,0,0):center.offset(0,0,offset);
            pose.pushPose();
            try {
                pose.translate(p.getX()-camera.x,center.getY()+height-camera.y,p.getZ()-camera.z);
                mc.getBlockRenderer().renderSingleBlock(Blocks.SMOOTH_STONE.defaultBlockState(),
                        pose,buffers,LightTexture.pack(8,8),OverlayTexture.NO_OVERLAY);
            } finally { pose.popPose(); }
        }
        buffers.endBatch();
    }
}
