package io.github.whileaway;

import io.github.whileaway.content.*;
import io.github.whileaway.content.NoteBlock;
import io.github.whileaway.entity.Wayfarer;
import io.github.whileaway.entity.FoldedFigure;
import io.github.whileaway.entity.Listener;
import io.github.whileaway.entity.Umbra;
import io.github.whileaway.entity.StoryNpc;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

@Mod(WhileAway.ID)
public final class WhileAway {
    public static final String ID = "whileaway";
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ID);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>,net.minecraft.world.level.levelgen.structure.StructureType<RailSiteStructure>> RAIL_SITE = STRUCTURES.register("rail_site",()->()->RailSiteStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>,net.minecraft.world.level.levelgen.structure.StructureType<ExcavationStructure>> EXCAVATION_SITE = STRUCTURES.register("excavation_site",()->()->ExcavationStructure.CODEC);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final DeferredBlock<StationBlock> STATION = BLOCKS.register("station_anchor", () -> new StationBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS).strength(4)));
    public static final DeferredBlock<RailBeamBlock> RAIL_BEAM = BLOCKS.register("rail_memory_beam", () -> new RailBeamBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WEATHERED_CUT_COPPER)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RailBeamEntity>> RAIL_BEAM_ENTITY = BLOCK_ENTITIES.register("rail_memory_beam", () -> BlockEntityType.Builder.of(RailBeamEntity::new, RAIL_BEAM.get()).build(null));
    public static final DeferredBlock<NoteBlock> WARNING = BLOCKS.register("warning_note", () -> new NoteBlock("warning", BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
    public static final DeferredBlock<NoteBlock> EVACUATION = BLOCKS.register("evacuation_note", () -> new NoteBlock("evacuation", BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
    public static final DeferredBlock<NoteBlock> PERSONAL = BLOCKS.register("personal_note", () -> new NoteBlock("personal", BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
    public static final DeferredBlock<RelayBlock> RELAY = BLOCKS.register("signal_relay", () -> new RelayBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s -> s.getValue(RelayBlock.LIT)?12:3)));
    public static final DeferredBlock<ReturnLightBlock> RETURN_LIGHT=BLOCKS.register("return_light",()->new ReturnLightBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SEA_LANTERN).strength(-1,3600000).lightLevel(s->15)));
    public static final DeferredBlock<NoteBlock> CITY_INTAKE=BLOCKS.register("city_intake_note",()->new NoteBlock("city_intake",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
    public static final DeferredBlock<NoteBlock> CITY_HOME=BLOCKS.register("city_home_note",()->new NoteBlock("city_home",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
    public static final DeferredBlock<NoteBlock> CITY_SIREN=BLOCKS.register("city_siren_note",()->new NoteBlock("city_siren",BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
    public static final DeferredBlock<LifeObservationBlock> ROUTE_TRACE=BLOCKS.register("return_route_trace",()->new LifeObservationBlock(false,BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)));
    public static final DeferredBlock<LifeObservationBlock> MAINTENANCE_TAG=BLOCKS.register("maintenance_tag",()->new LifeObservationBlock(true,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StationEntity>> STATION_ENTITY = BLOCK_ENTITIES.register("station_anchor", () -> BlockEntityType.Builder.of(StationEntity::new, STATION.get()).build(null));
    public static final DeferredHolder<EntityType<?>, EntityType<Wayfarer>> WAYFARER = ENTITIES.register("wayfarer", () -> EntityType.Builder.<Wayfarer>of(Wayfarer::new, MobCategory.MONSTER).sized(0.75f, 2.6f).clientTrackingRange(10).build("whileaway:wayfarer"));
    public static final DeferredHolder<EntityType<?>, EntityType<FoldedFigure>> FOLDED_FIGURE = ENTITIES.register("folded_figure", () -> EntityType.Builder.<FoldedFigure>of(FoldedFigure::new, MobCategory.MONSTER).sized(.85f,2.35f).noSave().clientTrackingRange(8).build("whileaway:folded_figure"));
    public static final DeferredHolder<EntityType<?>, EntityType<Umbra>> UMBRA = ENTITIES.register("umbra", () -> EntityType.Builder.<Umbra>of(Umbra::new, MobCategory.MONSTER).sized(.72f,1.9f).noSave().clientTrackingRange(8).build("whileaway:umbra"));
    public static final DeferredHolder<EntityType<?>, EntityType<Listener>> LISTENER = ENTITIES.register("listener", () -> EntityType.Builder.<Listener>of(Listener::new, MobCategory.MONSTER).sized(1.3f,1.3f).noSave().clientTrackingRange(8).build("whileaway:listener"));
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.whileaway.entity.Afterimage>> AFTERIMAGE = ENTITIES.register("afterimage", () -> EntityType.Builder.<io.github.whileaway.entity.Afterimage>of(io.github.whileaway.entity.Afterimage::new, MobCategory.MONSTER).sized(.95f,2.65f).noSave().clientTrackingRange(8).build("whileaway:afterimage"));
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.whileaway.entity.Thicket>> THICKET = ENTITIES.register("thicket", () -> EntityType.Builder.<io.github.whileaway.entity.Thicket>of(io.github.whileaway.entity.Thicket::new, MobCategory.MONSTER).sized(.82f,1.85f).noSave().clientTrackingRange(8).build("whileaway:thicket"));
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.whileaway.entity.Siltjaw>> SILTJAW = ENTITIES.register("siltjaw", () -> EntityType.Builder.<io.github.whileaway.entity.Siltjaw>of(io.github.whileaway.entity.Siltjaw::new, MobCategory.MONSTER).sized(1.1f,.75f).noSave().clientTrackingRange(8).build("whileaway:siltjaw"));
    public static final DeferredHolder<EntityType<?>, EntityType<StoryNpc>> STORY_NPC = ENTITIES.register("story_npc", () -> EntityType.Builder.<StoryNpc>of(StoryNpc::new, MobCategory.CREATURE).sized(.6f,1.95f).clientTrackingRange(10).build("whileaway:story_npc"));
    public static final DeferredItem<NoteItem> WARNING_BOOK = ITEMS.register("warning_record", () -> new NoteItem("warning"));
    public static final DeferredItem<NoteItem> EVACUATION_BOOK = ITEMS.register("evacuation_record", () -> new NoteItem("evacuation"));
    public static final DeferredItem<NoteItem> PERSONAL_BOOK = ITEMS.register("personal_record", () -> new NoteItem("personal"));
    public static final DeferredItem<NoteItem> CITY_INTAKE_BOOK=ITEMS.register("city_intake_record",()->new NoteItem("city_intake"));
    public static final DeferredItem<NoteItem> CITY_HOME_BOOK=ITEMS.register("city_home_record",()->new NoteItem("city_home"));
    public static final DeferredItem<NoteItem> CITY_SIREN_BOOK=ITEMS.register("city_siren_record",()->new NoteItem("city_siren"));
    public static final DeferredItem<RailSurveyKit> RAIL_SURVEY_KIT = ITEMS.register(
        "rail_survey_kit", () -> new RailSurveyKit(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> WAYFARER_EGG = ITEMS.register("wayfarer_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(WAYFARER, 0x23272b, 0xc6bda4, new Item.Properties()));
    public static final DeferredHolder<SoundEvent, SoundEvent> FIGURE_UNFOLD = sound("figure_unfold");
    public static final DeferredHolder<SoundEvent, SoundEvent> LISTENER_CALL = sound("listener_call");
    public static final DeferredHolder<SoundEvent, SoundEvent> HORIZON_TENSION = sound("horizon_tension");
    public static final DeferredHolder<SoundEvent, SoundEvent> UMBRA_WARNING = sound("umbra_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> UMBRA_WINDUP = sound("umbra_windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXCAVATION_CART = sound("excavation_cart");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISPATCH_DEPARTURE = sound("dispatch_departure");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISPATCH_REPLY = sound("dispatch_reply");
    public static final DeferredHolder<SoundEvent, SoundEvent> DISPATCH_ABSENT = sound("dispatch_absent");
    public static final DeferredHolder<SoundEvent, SoundEvent> AFTERIMAGE_WARNING = sound("afterimage_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> AFTERIMAGE_WINDUP = sound("afterimage_windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> AFTERIMAGE_WITHDRAW = sound("afterimage_withdraw");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_INSTRUMENT = sound("weather_instrument");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_REVERSE = sound("weather_reverse");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_HUSH = sound("weather_hush");
    public static final DeferredHolder<SoundEvent, SoundEvent> THICKET_WARNING = sound("thicket_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> THICKET_WINDUP = sound("thicket_windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> THICKET_WITHDRAW = sound("thicket_withdraw");
    public static final DeferredHolder<SoundEvent, SoundEvent> POST_WOOD_KNOCK = sound("post_wood_knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> POST_SHELF_REPLY = sound("post_shelf_reply");
    public static final DeferredHolder<SoundEvent, SoundEvent> POST_AISLE_STEP = sound("post_aisle_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNOCK = sound("distant_knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEPS = sound("returning_steps");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH = sound("wayfarer_breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> ATTACK = sound("wayfarer_attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROUTE_WARNING = sound("wayfarer_warning");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAG = sound("wayfarer_drag");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEPART = sound("wayfarer_depart");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIGNAL = sound("signal_wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOLVE = sound("homeward");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNEASE = sound("station_unease");
    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("story", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.whileaway"))
        .icon(() -> WARNING_BOOK.get().getDefaultInstance())
        .displayItems((p, out) -> {
            ITEMS.getEntries().forEach(i -> out.accept(i.get()));
        }).build());
    public WhileAway(IEventBus bus, ModContainer container) {
        BLOCKS.getEntries().forEach(b -> ITEMS.registerSimpleBlockItem(b.getId().getPath(), b));
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus); BLOCK_ENTITIES.register(bus);
        SOUNDS.register(bus); TABS.register(bus);
        STRUCTURES.register(bus);
        bus.addListener(this::attributes);
        container.registerConfig(ModConfig.Type.SERVER, StoryConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, AfterimageEvents.SPEC,"whileaway-afterimage-server.toml");
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> {
            var registrar=event.registrar("2");
            registrar.playToClient(ScenePayload.TYPE,ScenePayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientScene.receive(payload)));
            registrar.playToClient(HallEchoPayload.TYPE,HallEchoPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientHallEcho.receive(payload)));
            registrar.playToClient(AnnexEchoPayload.TYPE,AnnexEchoPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientAnnexEcho.receive(payload)));
            registrar.playToClient(HorizonPayload.TYPE,HorizonPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientHorizonEvent.receive(payload)));
            registrar.playToClient(SupperEchoPayload.TYPE,SupperEchoPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientSupperEcho.receive(payload)));
            registrar.playToClient(TransferEchoPayload.TYPE,TransferEchoPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientTransferEcho.receive(payload)));
            registrar.playToClient(ShadowTracePayload.TYPE,ShadowTracePayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientShadowTrace.receive(payload)));
            registrar.playToClient(MemoryFragmentPayload.TYPE,MemoryFragmentPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientMemoryFragment.receive(payload)));
            registrar.playToClient(HomeEchoPayload.TYPE,HomeEchoPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientHomeEcho.receive(payload)));
            registrar.playToClient(ForestEchoPayload.TYPE,ForestEchoPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientForestEcho.receive(payload)));
            registrar.playToClient(UnclaimedPayload.TYPE,UnclaimedPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientUnclaimed.receive(payload)));
            registrar.playToClient(EmptyTrainPayload.TYPE,EmptyTrainPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientEmptyTrain.receive(payload)));
            registrar.playToClient(CollapseReturnPayload.TYPE,CollapseReturnPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientCollapseEvent.receiveReturn(payload)));
            registrar.playToClient(CollapsePayload.TYPE,CollapsePayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientCollapseEvent.receive(payload)));
            registrar.playToClient(HorizonTracePayload.TYPE,HorizonTracePayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientHorizonEvent.receiveTrace(payload)));
            registrar.playToClient(DeepEchoPayload.TYPE,DeepEchoPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientDeepEcho.receive(payload)));
            registrar.playToClient(ExcavationPayload.TYPE,ExcavationPayload.CODEC,
                (payload,context)->context.enqueueWork(()->io.github.whileaway.client.ClientExcavation.receive(payload)));
            registrar.playToServer(SceneAck.TYPE,SceneAck.CODEC,(payload,context)->context.enqueueWork(()->{
                if(context.player() instanceof net.minecraft.server.level.ServerPlayer p)SceneRecovery.acknowledge(p,payload);
            }));
        });
        NeoForge.EVENT_BUS.register(new StoryEvents());
        NeoForge.EVENT_BUS.register(new PassageApproachEvents());
        NeoForge.EVENT_BUS.register(new DispatchEchoEvents());
        NeoForge.EVENT_BUS.register(new WeatherAnomalyEvents());
        NeoForge.EVENT_BUS.register(new PostEchoEvents());
        NeoForge.EVENT_BUS.register(new UnclaimedEvents());
        NeoForge.EVENT_BUS.register(new BackflowEvents());
        NeoForge.EVENT_BUS.register(new ForestEchoEvents());
        NeoForge.EVENT_BUS.register(new ThicketEvents());
        NeoForge.EVENT_BUS.register(new ThresholdEvents());
        NeoForge.EVENT_BUS.register(new HomeEchoEvents());
        NeoForge.EVENT_BUS.register(new MemoryFragmentEvents());
        NeoForge.EVENT_BUS.register(new ShadowTraceEvents());
        NeoForge.EVENT_BUS.register(new SupperEchoEvents());
        NeoForge.EVENT_BUS.register(new MusterEchoEvents());
        NeoForge.EVENT_BUS.register(new TransferEchoEvents());
        NeoForge.EVENT_BUS.register(new FishingEchoEvents());
        NeoForge.EVENT_BUS.register(new SiltjawEvents());
        NeoForge.EVENT_BUS.register(new HallEchoEvents());
        NeoForge.EVENT_BUS.register(new HorizonEvents());
        NeoForge.EVENT_BUS.register(new CollapseEvents());
        NeoForge.EVENT_BUS.register(new CollapseReturnEvents());
        NeoForge.EVENT_BUS.register(new EmptyTrainEvents());
        NeoForge.EVENT_BUS.register(new DeepEchoEvents());
        NeoForge.EVENT_BUS.register(new UmbraEvents());
        if (System.getProperty("whileaway.railBatchDir") != null) {
            NeoForge.EVENT_BUS.register(new RailWorldgenBatch());
        }
        NeoForge.EVENT_BUS.register(new OpeningEvents());
        NeoForge.EVENT_BUS.register(new CityDistrict());
        NeoForge.EVENT_BUS.register(new CityHorror());
        NeoForge.EVENT_BUS.register(new SceneRecovery());
        NeoForge.EVENT_BUS.register(new StoryActors());
        NeoForge.EVENT_BUS.register(new CanonicalRecovery());
        NeoForge.EVENT_BUS.register(new NpcEvents());
        NeoForge.EVENT_BUS.register(new ReturnNetworkEvents());
    }
    private void attributes(EntityAttributeCreationEvent event) { event.put(WAYFARER.get(), Wayfarer.attributes().build()); event.put(FOLDED_FIGURE.get(),FoldedFigure.attributes().build()); event.put(LISTENER.get(),Listener.attributes().build()); event.put(UMBRA.get(),Umbra.attributes().build()); event.put(AFTERIMAGE.get(),io.github.whileaway.entity.Afterimage.attributes().build()); event.put(THICKET.get(),io.github.whileaway.entity.Thicket.attributes().build()); event.put(SILTJAW.get(),io.github.whileaway.entity.Siltjaw.attributes().build()); event.put(STORY_NPC.get(),StoryNpc.attributes().build()); }
}
