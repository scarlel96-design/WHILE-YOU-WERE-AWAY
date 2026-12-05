package io.github.whileaway.client;

import io.github.whileaway.WhileAway;
import io.github.whileaway.entity.Wayfarer;
import io.github.whileaway.entity.FoldedFigure;
import io.github.whileaway.entity.Listener;
import io.github.whileaway.entity.Umbra;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@EventBusSubscriber(modid=WhileAway.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(WhileAway.RAIL_BEAM_ENTITY.get(),RailBeamRenderer::new);
        event.registerEntityRenderer(WhileAway.WAYFARER.get(), Renderer::new);
        event.registerEntityRenderer(WhileAway.FOLDED_FIGURE.get(), FigureRenderer::new);
        event.registerEntityRenderer(WhileAway.STORY_NPC.get(), NpcRenderer::new);
        event.registerEntityRenderer(WhileAway.LISTENER.get(), ListenerRenderer::new);
        event.registerEntityRenderer(WhileAway.UMBRA.get(), UmbraRenderer::new);
    }
    public static final class NpcRenderer extends net.minecraft.client.renderer.entity.MobRenderer<io.github.whileaway.entity.StoryNpc,net.minecraft.client.model.VillagerModel<io.github.whileaway.entity.StoryNpc>> {
        public NpcRenderer(EntityRendererProvider.Context context){super(context,new net.minecraft.client.model.VillagerModel<>(context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.VILLAGER)),.45f);}
        @Override public ResourceLocation getTextureLocation(io.github.whileaway.entity.StoryNpc entity){return ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");}
    }
    public static final class UmbraModel extends GeoModel<Umbra> {
        @Override public ResourceLocation getModelResource(Umbra entity){return WhileAway.id("geo/umbra.geo.json");}
        @Override public ResourceLocation getTextureResource(Umbra entity){return WhileAway.id("textures/entity/umbra.png");}
        @Override public ResourceLocation getAnimationResource(Umbra entity){return WhileAway.id("animations/umbra.animation.json");}
    }
    public static final class UmbraRenderer extends GeoEntityRenderer<Umbra> {
        public UmbraRenderer(EntityRendererProvider.Context context){super(context,new UmbraModel());shadowRadius=.35f;}
    }
    public static final class ListenerModel extends GeoModel<Listener> {
        @Override public ResourceLocation getModelResource(Listener entity){return WhileAway.id("geo/listener.geo.json");}
        @Override public ResourceLocation getTextureResource(Listener entity){return WhileAway.id("textures/entity/listener.png");}
        @Override public ResourceLocation getAnimationResource(Listener entity){return WhileAway.id("animations/listener.animation.json");}
    }
    public static final class ListenerRenderer extends GeoEntityRenderer<Listener> {
        public ListenerRenderer(EntityRendererProvider.Context context){super(context,new ListenerModel());shadowRadius=.65f;}
    }
    public static final class FigureModel extends GeoModel<FoldedFigure> {
        @Override public ResourceLocation getModelResource(FoldedFigure entity){return WhileAway.id("geo/folded_figure.geo.json");}
        @Override public ResourceLocation getTextureResource(FoldedFigure entity){return WhileAway.id("textures/entity/folded_figure.png");}
        @Override public ResourceLocation getAnimationResource(FoldedFigure entity){return WhileAway.id("animations/folded_figure.animation.json");}
    }
    public static final class FigureRenderer extends GeoEntityRenderer<FoldedFigure> {
        public FigureRenderer(EntityRendererProvider.Context context){super(context,new FigureModel());shadowRadius=.42f;}
    }
    public static final class Model extends GeoModel<Wayfarer> {
        @Override public ResourceLocation getModelResource(Wayfarer entity) { return WhileAway.id("geo/wayfarer.geo.json"); }
        @Override public ResourceLocation getTextureResource(Wayfarer entity) {
            return WhileAway.id("textures/entity/wayfarer/workcoat-v2.png");
        }
        @Override public ResourceLocation getAnimationResource(Wayfarer entity) { return WhileAway.id("animations/wayfarer.animation.json"); }
    }
    public static final class Renderer extends GeoEntityRenderer<Wayfarer> {
        public Renderer(EntityRendererProvider.Context context) { super(context,new Model()); shadowRadius=.55f; }
    }
}
