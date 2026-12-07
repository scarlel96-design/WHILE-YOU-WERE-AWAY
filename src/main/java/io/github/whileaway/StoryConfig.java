package io.github.whileaway;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class StoryConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENCOUNTERS, MUSIC, HALL_PRESSURE, HALL_FIGURE, HORIZON_EVENT, LISTENER, DEEP_ECHO, UMBRA, DISPATCH_ECHO, COLLAPSE_EVENT, EMPTY_TRAIN, WEATHER_ANOMALY, POST_ECHO, UNCLAIMED, BACKFLOW, FOREST_ECHO, THICKET, THRESHOLD, HOME_ECHO, MEMORY_FRAGMENT, WALL_TRACE, SUPPER_ECHO, MUSTER_ECHO, TRANSFER_ECHO, FISHING_ECHO, SILTJAW;
    public static final ModConfigSpec.DoubleValue SOUND_GAIN;
    public static final ModConfigSpec.IntValue COOLDOWN_SECONDS;
    static {
        var b = new ModConfigSpec.Builder();
        ENCOUNTERS = b.comment("Allow the first encounter after the signal is restored. Does not erase progress.").define("encounters", true);
        MUSIC = b.comment("Play original, brief story cues. Vanilla music remains otherwise unchanged.").define("storyMusic", true);
        SOUND_GAIN = b.comment("Multiplier for this mod's effects; Minecraft sound sliders still apply.").defineInRange("soundGain", 0.65, 0.0, 1.0);
        COOLDOWN_SECONDS = b.comment("Minimum time between scripted events. Reading adds a separate grace period.").defineInRange("eventCooldownSeconds", 90, 20, 900);
        HALL_PRESSURE = b.comment("Allow a single warned pressure pulse inside the marked waiting hall hazard. Disable without changing world data.").define("hallPressure", true);
        HALL_FIGURE = b.comment("Allow the optional short-lived folded figure encounter in intact waiting halls.").define("hallFigure",true);
        HORIZON_EVENT = b.comment("Allow the optional distant railway event after field investigation.").define("horizonEvent",true);
        LISTENER=b.comment("Allow the optional movement-sensitive listener encounter after passage research.").define("listenerEncounter",true);
        DEEP_ECHO=b.comment("Allow the optional deep mining rhythm anomaly. No physical block changes.").define("deepEcho",true);
        UMBRA=b.comment("Allow the optional light-sensitive cave creature after the deep echo.").define("umbraEncounter",true);
        DISPATCH_ECHO=b.comment("Allow the optional private dispatch archive echo. Disable without changing records or world data.").define("dispatchEcho",true);
        COLLAPSE_EVENT=b.comment("Allow the optional distant collapse after archive research. No physical world changes.").define("collapseEvent",true);
        EMPTY_TRAIN=b.comment("Allow the optional empty train encounter after collapse research.").define("emptyTrain",true);
        WEATHER_ANOMALY=b.comment("Allow the optional weather station instrument anomaly. No physical weather changes.").define("weatherAnomaly",true);
        POST_ECHO=b.comment("Allow the optional private postal echo. No inventory or terrain changes.").define("postEcho",true);
        UNCLAIMED=b.comment("Allow the optional private lost-property apparition. No physical item or terrain changes.").define("unclaimedEncounter",true);
        BACKFLOW=b.comment("Allow the optional private waterworks reverse-flow anomaly. No changes to water or terrain.").define("waterworksBackflow",true);
        FOREST_ECHO=b.comment("Allow the optional dusk woodland echo. No physical entity or terrain changes.").define("forestEcho",true);
        THICKET=b.comment("Allow the optional bounded woodland pursuer after a completed forest echo.").define("thicketEncounter",true);
        THRESHOLD=b.comment("Allow rare nonhostile sounds at a familiar closed doorway. No changes to home, bed, door or inventory.").define("homeThreshold",true);
        HOME_ECHO=b.comment("Allow a nonhostile replica of a familiar closed doorway after a fresh return.").define("homeEcho",true);
        MEMORY_FRAGMENT=b.comment("Allow an optional opening-route recollection at a completed archive.").define("memoryFragment",true);
        WALL_TRACE=b.comment("Allow the fixed optional wall anomaly at an intact observation annex.").define("wallTrace",true);
        SUPPER_ECHO=b.comment("Allow the optional private communal kitchen service echo. No physical items or world changes.").define("supperEcho",true);
        MUSTER_ECHO=b.comment("Allow the optional private muster route echo. No actors or world changes.").define("musterEcho",true);
        TRANSFER_ECHO=b.comment("Allow the optional private blank docket anomaly. No physical records or world changes.").define("transferEcho",true);
        FISHING_ECHO=b.comment("Allow the optional black waterline while fishing. Does not modify fishing, water or loot.").define("fishingEcho",true);
        SILTJAW=b.comment("Allow the optional bounded submerged threat after a completed black waterline.").define("siltjawEncounter",true);
        SPEC = b.build();
    }
    private StoryConfig() {}
}
