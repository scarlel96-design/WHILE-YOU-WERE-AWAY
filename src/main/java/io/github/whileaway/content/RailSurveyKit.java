package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import io.github.whileaway.StoryEvents;
import net.minecraft.sounds.SoundSource;
import io.github.whileaway.core.RailSurveyLogic;
import io.github.whileaway.core.RailSurveyLogic.Observation;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Optional hand-held survey tool. It checks loaded chunks only.
 * Its observations live on the item, not in campaign save data.
 */
public final class RailSurveyKit extends Item {
    public static final int SEARCH_RADIUS_CHUNKS = 6;
    private static final int COOLDOWN_TICKS = 300;
    private static final String OBSERVATIONS_KEY = "whileawayRailObservations";
    private static final String LAMPS_KEY = "whileawayRailLampObservations";

    public RailSurveyKit(Properties properties) {
        super(properties);
    }

    public static int observations(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getInt(OBSERVATIONS_KEY) & RailSurveyLogic.COMPLETE_MASK;
    }

    /** A recorded sign cannot be counted twice on the same item. */
    public static boolean remember(ItemStack stack, Observation observation) {
        int before = observations(stack);
        int after = RailSurveyLogic.record(before, observation);
        if (after == before) return false;
        CustomData.update(DataComponents.CUSTOM_DATA, stack,
                tag -> tag.putInt(OBSERVATIONS_KEY, after));
        return true;
    }

    public static int lampObservations(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getInt(LAMPS_KEY) & RailSurveyLogic.LAMP_MASK;
    }

    public static boolean rememberLamp(ItemStack stack, RailLampObservation.Reading reading) {
        if (reading == null || reading.site() == Observation.NONE
                || (observations(stack) & RailSurveyLogic.flag(reading.site())) == 0) return false;
        int before = lampObservations(stack);
        int after = RailSurveyLogic.recordLamp(before, reading.site(), reading.lit());
        if (before == after) return false;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(LAMPS_KEY, after));
        return true;
    }

    private static Component lampSummary(ItemStack stack) {
        int mask = lampObservations(stack);
        return Component.translatable("story.whileaway.rail_survey.lamp.summary",
                Component.translatable("story.whileaway.rail_survey.lamp.state."
                        + RailSurveyLogic.lampStatus(mask, Observation.SIGNAL_OFFICE)),
                Component.translatable("story.whileaway.rail_survey.lamp.state."
                        + RailSurveyLogic.lampStatus(mask, Observation.MAINTENANCE_PASSAGE)));
    }

    /** Read only a real sign's front text. Invalid or altered signs give no fact. */
    public static Observation readSign(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SignBlockEntity sign)) {
            return Observation.NONE;
        }
        var lines = new ArrayList<String>(4);
        for (int i = 0; i < 4; i++) {
            lines.add(sign.getFrontText().getMessage(i, false).getString());
        }
        return RailSurveyLogic.identify(lines);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.PASS;
        if (ShadowComparison.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (EvacuationAudit.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (TransferNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (MusterNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (KitchenNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (WaterworksNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (LedgerAudit.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (LostPropertyNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (PostNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (WeatherNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (DispatchNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (ExcavationNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (ShelterNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        if (AnnexNotebook.read(player, context.getItemInHand(), context.getClickedPos()))
            return InteractionResult.SUCCESS;
        Observation observed = readSign(context.getLevel(), context.getClickedPos());
        if (observed == Observation.NONE) {
            var reading = RailLampObservation.inspect(player.serverLevel(), context.getClickedPos());
            if (reading == null) return InteractionResult.PASS;
            ItemStack notebook = context.getItemInHand();
            if ((observations(notebook) & RailSurveyLogic.flag(reading.site())) == 0) {
                player.displayClientMessage(Component.translatable(
                        "story.whileaway.rail_survey.lamp.first_sign"), false);
                return InteractionResult.SUCCESS;
            }
            int previous = lampObservations(notebook);
            boolean added = rememberLamp(notebook, reading);
            player.displayClientMessage(Component.translatable(
                    added ? "story.whileaway.rail_survey.lamp.recorded"
                          : "story.whileaway.rail_survey.lamp.repeat",
                    Component.translatable("story.whileaway.rail_survey.lamp.state."
                            + (reading.lit() ? "on" : "off"))), false);
            player.displayClientMessage(lampSummary(notebook), false);
            if (added && !player.isSpectator() && player.isAlive()
                    && RailSurveyLogic.passageEcho(previous, lampObservations(notebook), reading.site())) {
                // Private atmosphere cue. No block, actor, checkpoint or world write.
                StoryEvents.sound(player, WhileAway.KNOCK.get(), SoundSource.BLOCKS,
                        context.getClickedPos().below(), 0.45f);
                player.displayClientMessage(Component.translatable(
                        "story.whileaway.rail_survey.passage_echo"), true);
            }
            if (added && !RailSurveyLogic.lampsCompared(previous)
                    && RailSurveyLogic.lampsCompared(lampObservations(notebook))) {
                player.displayClientMessage(Component.translatable(
                        "story.whileaway.rail_survey.lamp.compare"), false);
            }
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = context.getItemInHand();
        int before = observations(stack);
        boolean added = remember(stack, observed);
        String key = switch (observed) {
            case SIGNAL_OFFICE -> "story.whileaway.rail_survey.office";
            case MAINTENANCE_PASSAGE -> "story.whileaway.rail_survey.passage";
            case NONE -> throw new IllegalStateException("unreachable observation");
        };
        player.displayClientMessage(Component.translatable(added
                ? key : "story.whileaway.rail_survey.already"), false);
        if (added) {
            player.displayClientMessage(Component.translatable(
                    "story.whileaway.rail_survey.lamp.instructions"), false);
        }
        if (added && !RailSurveyLogic.complete(before)
                && RailSurveyLogic.complete(observations(stack))) {
            player.displayClientMessage(
                    Component.translatable("story.whileaway.rail_survey.compare"), false);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.success(stack);
        }
        if (player.isShiftKeyDown()) {
            server.displayClientMessage(lampSummary(stack), false);
            ShelterNotebook.showComparison(server,stack);
            ExcavationNotebook.summary(server,stack);
            DispatchNotebook.summary(server,stack);
            WeatherNotebook.summary(server,stack);
            PostNotebook.summary(server,stack);
            LostPropertyNotebook.summary(server,stack);
            FieldComparison.summary(server,stack);
            LedgerAudit.summary(server,stack);
            WaterworksNotebook.summary(server,stack);
            KitchenNotebook.summary(server,stack);
            MusterNotebook.summary(server,stack);
            EvacuationAudit.summary(server,stack);
            TransferNotebook.summary(server,stack);
            WoodlandTrace.collect(server,stack);
            WoodlandTrace.summary(server,stack);
            io.github.whileaway.HomeEchoEvents.collect(server,stack);
            HomeEchoNotebook.summary(server,stack);
            MemoryFragmentNotebook.summary(server,stack);
            ShadowTraceNotebook.summary(server,stack);
            ViewpointTrace.summary(server,stack);
            ShadowComparison.summary(server,stack);
            if (RailSurveyLogic.lampsCompared(lampObservations(stack))) {
                server.displayClientMessage(Component.translatable(
                        "story.whileaway.rail_survey.lamp.compare"), false);
            }
            return InteractionResultHolder.success(stack);
        }
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);

        if (!level.dimension().equals(Level.OVERWORLD)) {
            server.displayClientMessage(
                    Component.translatable("story.whileaway.rail_survey.overworld"), false);
            return InteractionResultHolder.success(stack);
        }
        if(!io.github.whileaway.CollapseReturnEvents.offer(server,stack)&&!io.github.whileaway.CollapseEvents.offer(server,stack)&&!io.github.whileaway.EmptyTrainEvents.offer(server,stack)&&!io.github.whileaway.AfterimageEvents.offer(server,stack)){
            if(ShelterNotebook.horizonRecorded(stack))io.github.whileaway.HorizonEvents.offerTrace(server,stack);
            else if(!io.github.whileaway.HorizonEvents.offer(server,stack))
                io.github.whileaway.ListenerEvents.offer(server,stack);
        }
        var hits = closestLoadedStarts(server.serverLevel(), server.blockPosition());
        if (hits.isEmpty()) {
            server.displayClientMessage(
                    Component.translatable("story.whileaway.rail_survey.no_loaded_site"), false);
            return InteractionResultHolder.success(stack);
        }

        for (var entry : hits.entrySet()) {
            var hit=entry.getValue();
            String direction = RailSurveyLogic.direction(hit.dx(), hit.dz());
            String range = RailSurveyLogic.range(hit.distanceSquared());
            server.displayClientMessage(Component.translatable(
                    "story.whileaway.rail_survey.reading_site",
                    Component.translatable("story.whileaway.rail_survey.site."+entry.getKey()),
                    Component.translatable("story.whileaway.rail_survey.direction." + direction),
                    Component.translatable("story.whileaway.rail_survey.range." + range)), false);
        }
        return InteractionResultHolder.success(stack);
    }

    public static java.util.List<String> surveyTypes(){
        return java.util.List.of("rail_signal_office","rail_maintenance_passage","repeated_waiting_hall",
                "observation_annex","return_shelter","abandoned_excavation","dispatch_archive",
                "weather_station","post_sorting_office","lost_property_depot","waterworks","communal_kitchen","muster_point","transfer_station");
    }

    private record SurveyHit(int dx, int dz, long distanceSquared) {}

    private static java.util.Map<String,SurveyHit> closestLoadedStarts(ServerLevel level, BlockPos playerPos) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var targets = new java.util.LinkedHashMap<String,Structure>();
        for(String id:surveyTypes()){
            if(id.equals("abandoned_excavation")&&playerPos.getY()>0)continue;
            var target=registry.get(WhileAway.id(id));
            if(target!=null)targets.put(id,target);
        }

        var chunks = level.getChunkSource();
        int centerX = playerPos.getX() >> 4;
        int centerZ = playerPos.getZ() >> 4;
        var closest = new java.util.LinkedHashMap<String,SurveyHit>();

        // getChunkNow does not generate or synchronously load other chunks.
        for (int dx = -SEARCH_RADIUS_CHUNKS; dx <= SEARCH_RADIUS_CHUNKS; dx++) {
            for (int dz = -SEARCH_RADIUS_CHUNKS; dz <= SEARCH_RADIUS_CHUNKS; dz++) {
                var chunk = chunks.getChunkNow(centerX + dx, centerZ + dz);
                if (chunk == null) continue;
                for (var entry : targets.entrySet()) {
                    StructureStart start = chunk.getStartForStructure(entry.getValue());
                    if (start == null || !start.isValid()) continue;
                    var pos = start.getBoundingBox().getCenter();
                    int east = pos.getX() - playerPos.getX();
                    int south = pos.getZ() - playerPos.getZ();
                    long distance = (long) east * east + (long) south * south;
                    var previous=closest.get(entry.getKey());
                    if (previous == null || distance < previous.distanceSquared()) {
                        closest.put(entry.getKey(),new SurveyHit(east, south, distance));
                    }
                }
            }
        }
        return closest;
    }
}
