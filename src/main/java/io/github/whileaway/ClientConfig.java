package io.github.whileaway;
import net.neoforged.neoforge.common.ModConfigSpec;
public final class ClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue CINEMATIC_OVERLAY, HALL_SPATIAL_EFFECTS, ANNEX_SPATIAL_EFFECTS, HORIZON_SPATIAL_EFFECTS, DEEP_ECHO_SPATIAL_EFFECTS, EXCAVATION_SPATIAL_EFFECTS, COLLAPSE_SPATIAL_EFFECTS, EMPTY_TRAIN_SPATIAL_EFFECTS, UNCLAIMED_SPATIAL_EFFECTS, FOREST_ECHO_SPATIAL_EFFECTS, HOME_ECHO_SPATIAL_EFFECTS, MEMORY_FRAGMENT_SPATIAL_EFFECTS, WALL_TRACE_SPATIAL_EFFECTS, SUPPER_SPATIAL_EFFECTS, TRANSFER_SPATIAL_EFFECTS;
    static {
        var b=new ModConfigSpec.Builder();
        CINEMATIC_OVERLAY=b.comment("Subtle scene edge shading/captions. No forced camera, strobe or control lock.").define("cinematicOverlay",true);
        HALL_SPATIAL_EFFECTS=b.comment("Draw the optional waiting hall ceiling illusion. Never changes blocks or collision.").define("hallSpatialEffects",true);
        ANNEX_SPATIAL_EFFECTS=b.comment("Draw the optional observation annex silhouette. No block changes, camera control or collision.").define("annexSpatialEffects",true);
        HORIZON_SPATIAL_EFFECTS=b.comment("Draw the optional distant railway. No flash, forced camera, world changes or collision.").define("horizonSpatialEffects",true);
        DEEP_ECHO_SPATIAL_EFFECTS=b.comment("Draw nonphysical rising rock fragments in deep caves.").define("deepEchoSpatialEffects",true);
        EXCAVATION_SPATIAL_EFFECTS=b.comment("Draw the optional workerless cart in the excavation chamber.").define("excavationSpatialEffects",true);
        COLLAPSE_SPATIAL_EFFECTS=b.comment("Draw the distant collapsing facility. No flash, collision or camera lock.").define("collapseSpatialEffects",true);
        EMPTY_TRAIN_SPATIAL_EFFECTS=b.comment("Draw the optional empty train illusion. No collision or camera control.").define("emptyTrainSpatialEffects",true);
        UNCLAIMED_SPATIAL_EFFECTS=b.comment("Draw the optional lost-property apparition. No collision or forced camera.").define("unclaimedSpatialEffects",true);
        FOREST_ECHO_SPATIAL_EFFECTS=b.comment("Draw the optional woodland silhouette. No collision or forced camera.").define("forestEchoSpatialEffects",true);
        HOME_ECHO_SPATIAL_EFFECTS=b.comment("Draw the optional displaced doorway. No physical or camera changes.").define("homeEchoSpatialEffects",true);
        MEMORY_FRAGMENT_SPATIAL_EFFECTS=b.comment("Draw the optional remembered gate without collision or camera changes.").define("memoryFragmentSpatialEffects",true);
        WALL_TRACE_SPATIAL_EFFECTS=b.comment("Draw the optional fixed wall trace. No light or world changes.").define("wallTraceSpatialEffects",true);
        SUPPER_SPATIAL_EFFECTS=b.comment("Draw optional nonphysical place settings at the communal kitchen.").define("supperSpatialEffects",true);
        TRANSFER_SPATIAL_EFFECTS=b.comment("Draw optional nonphysical blank docket sheets at the transfer office.").define("transferSpatialEffects",true);
        SPEC=b.build();
    }
    private ClientConfig() {}
}
