package io.github.whileaway.client;

import io.github.whileaway.WhileAway;
import io.github.whileaway.entity.Thicket;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@EventBusSubscriber(modid=WhileAway.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ThicketRenderer extends GeoEntityRenderer<Thicket> {
    public ThicketRenderer(EntityRendererProvider.Context c){super(c,new Model());shadowRadius=.38f;}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(WhileAway.THICKET.get(),ThicketRenderer::new);
    }
    private static final class Model extends GeoModel<Thicket>{
        @Override public ResourceLocation getModelResource(Thicket e){return WhileAway.id("geo/thicket.geo.json");}
        @Override public ResourceLocation getTextureResource(Thicket e){return WhileAway.id("textures/entity/thicket.png");}
        @Override public ResourceLocation getAnimationResource(Thicket e){return WhileAway.id("animations/thicket.animation.json");}
    }
}
