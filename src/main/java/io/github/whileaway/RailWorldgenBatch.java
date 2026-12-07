package io.github.whileaway;

import java.io.IOException;
import io.github.whileaway.content.RailSiteStructure;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Opt-in dedicated-server survey. Never runs in a normal game. */
public final class RailWorldgenBatch {
    private static final int[][] REGIONS = {{0,0},{1,0},{0,1},{-1,-1},{2,-1},{-1,2}};
    private static final int[][] ANNEX_REGIONS = {{0,0},{1,0},{0,1},{-1,-1},{2,-1},{-1,2},
            {2,0},{0,2},{1,1},{-1,0},{0,-1},{2,2}};
    private static final String[] TYPES = {"rail_signal_office", "rail_maintenance_passage", "repeated_waiting_hall", "observation_annex", "return_shelter", "abandoned_excavation", "abandoned_station", "dispatch_archive", "weather_station", "post_sorting_office", "lost_property_depot", "waterworks", "communal_kitchen", "muster_point","transfer_station"};

    @SubscribeEvent
    public void started(ServerStartedEvent event) throws IOException {
        String directory = System.getProperty("whileaway.railBatchDir");
        if (directory == null) return;
        var server = event.getServer();
        Path expected = Path.of(directory).toAbsolutePath().normalize();
        Path actual = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        long seed = Long.parseLong(System.getProperty("whileaway.railBatchSeed", ""));
        // The launcher creates a fresh, single-use directory and marker.
        if (!server.isDedicatedServer()
                || !actual.equals(expected.resolve("world"))
                || !Files.readString(expected.resolve(".rail-batch")).trim().equals(Long.toString(seed))
                || server.overworld().getSeed() != seed
                || !(server.overworld().getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator)
                || !server.getPlayerList().getPlayers().isEmpty()) {
            throw new IllegalStateException("RAIL_BATCH unsafe or unexpected world");
        }
        // Consume the marker before generating any survey chunks.
        Files.delete(expected.resolve(".rail-batch"));
        try {
            if("1".equals(System.getenv("WHILEAWAY_EXCAVATION_STAGE_PROBE"))){
                ExcavationStageProbe.run(server.overworld());
                return;
            }
            int samples=survey(server.overworld());
            System.out.println("RAIL_BATCH_DONE seed=" + seed + " samples=" + samples);
        } finally {
            // Request normal shutdown and saving. Never halt the JVM.
            server.halt(false);
        }
    }

    private static int survey(ServerLevel level) {
        int samples=0;
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var sets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        for (String type : TYPES) {
            Structure target = structures.get(WhileAway.id(type));
            if (target == null) throw new IllegalStateException("Missing structure: " + type);
            RandomSpreadStructurePlacement placement = null;
            for (var set : sets) {
                if (set.structures().stream().noneMatch(entry -> entry.structure().value() == target)) continue;
                if (placement != null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) {
                    throw new IllegalStateException("Unexpected placement contract: " + type);
                }
                placement = spread;
            }
            if (placement == null) throw new IllegalStateException("Missing structure set: " + type);
            var visited = new HashSet<Long>();
            for (int[] region : (type.equals("observation_annex")||type.equals("rail_signal_office")||type.equals("abandoned_excavation")||type.equals("dispatch_archive")||type.equals("weather_station")||type.equals("post_sorting_office")||type.equals("lost_property_depot")||type.equals("waterworks")||type.equals("communal_kitchen")||type.equals("muster_point")||type.equals("transfer_station")) ? ANNEX_REGIONS : REGIONS) {
                var candidate = placement.getPotentialStructureChunk(level.getSeed(),
                        region[0] * placement.spacing(), region[1] * placement.spacing());
                if (!visited.add(candidate.toLong())) throw new IllegalStateException("Duplicate candidate");
                // Replay the candidate with the same generator and seed, without placing blocks.
                var generator = level.getChunkSource().getGenerator();
                var context = new Structure.GenerationContext(level.registryAccess(), generator,
                        generator.getBiomeSource(), level.getChunkSource().randomState(),
                        level.getStructureManager(), level.getSeed(), candidate, level,
                        target.biomes()::contains);
                boolean placementAllowed = placement.isStructureChunk(
                        level.getChunkSource().getGeneratorState(), candidate.x, candidate.z);
                long replayStart=System.nanoTime();
                String layoutOutcome;
                if(target instanceof RailSiteStructure rail)layoutOutcome=rail.diagnosticOutcome(context);
                else if(target instanceof io.github.whileaway.content.ExcavationStructure excavation)
                    layoutOutcome=excavation.diagnosticOutcome(context);
                else if(type.equals("abandoned_station")&&target instanceof net.minecraft.world.level.levelgen.structure.structures.JigsawStructure station){
                    var point=station.findGenerationPoint(context);
                    if(point.isEmpty())layoutOutcome="LAYOUT_EMPTY";
                    else{
                        var p=point.orElseThrow().position();
                        var biome=generator.getBiomeSource().getNoiseBiome(p.getX()>>2,p.getY()>>2,p.getZ()>>2,context.randomState().sampler());
                        layoutOutcome=context.validBiome().test(biome)?"ACCEPTED":"BIOME_REJECTED";
                    }
                }else throw new IllegalStateException("Unexpected structure class");
                long replayNanos=System.nanoTime()-replayStart;
                long generationStart=System.nanoTime();
                // Request a FULL chunk from the real Overworld generator.
                LevelChunk chunk = level.getChunk(candidate.x, candidate.z);
                long generationNanos=System.nanoTime()-generationStart;
                System.out.println("RAIL_TIMING seed="+level.getSeed()+" type="+type+" region="+region[0]+","+region[1]
                        +" replayNanos="+replayNanos+" chunkNanos="+generationNanos);
                var start = chunk.getStartForStructure(target);
                boolean valid = start != null && start.isValid();
                boolean physical = false;
                if (valid) {
                    physical = switch (type) {
                        case "rail_signal_office" -> RailWorldgenProbe.containsBeam(level, start);
                        case "rail_maintenance_passage" -> RailWorldgenProbe.containsMaintenanceFurniture(level, start);
                        case "repeated_waiting_hall" -> RailWorldgenProbe.containsWaitingHall(level, start);
                        case "observation_annex" -> RailWorldgenProbe.containsObservationAnnex(level,start);
                        case "return_shelter" -> RailWorldgenProbe.containsReturnShelter(level,start);
                        case "abandoned_excavation" -> RailWorldgenProbe.containsExcavation(level,start);
                        case "abandoned_station" -> RailWorldgenProbe.containsStationStoryObjects(level,start);
                        case "dispatch_archive" -> RailWorldgenProbe.containsDispatchArchive(level,start);
                        case "weather_station" -> RailWorldgenProbe.containsWeatherStation(level,start);
                        case "post_sorting_office" -> RailWorldgenProbe.containsPostOffice(level,start);
                        case "lost_property_depot" -> RailWorldgenProbe.containsLostProperty(level,start);
                        case "waterworks" -> RailWorldgenProbe.containsWaterworks(level,start);
                        case "communal_kitchen" -> RailWorldgenProbe.containsKitchen(level,start);
                        case "muster_point" -> RailWorldgenProbe.containsMuster(level,start);
                        case "transfer_station" -> RailWorldgenProbe.containsTransfer(level,start);
                        default -> throw new IllegalStateException("Unexpected survey type");
                    };
                }
                if(type.equals("abandoned_excavation")){
                    String approach=!valid?"NO_START":RailWorldgenProbe.containsExcavationApproach(level,start)?"OPEN":"BLOCKED";
                    if(valid){
                        // The approach probe has already loaded the bounded mouth chunks.
                        RailWorldgenProbe.profileExcavation(level,start,region[0],region[1]);
                        if(!physical||!approach.equals("OPEN"))RailWorldgenProbe.diagnoseExcavation(level,start);
                    }
                    System.out.println("RAIL_BATCH_EXCAVATION_APPROACH seed="+level.getSeed()
                            +" region="+region[0]+","+region[1]+" status="+approach);
                }
                int x = candidate.x * 16 + 8;
                int z = candidate.z * 16 + 8;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                String biome = level.getBiome(new BlockPos(x, y, z)).unwrapKey()
                        .map(key -> key.location().toString()).orElse("unknown");
                System.out.println("RAIL_BATCH_SAMPLE seed=" + level.getSeed()
                        + " type=" + type + " region=" + region[0] + "," + region[1]
                        + " chunk=" + candidate.x + "," + candidate.z
                        + " biome=" + biome + " start=" + (valid ? 1 : 0)
                        + " physical=" + (physical ? 1 : 0));
                System.out.println("RAIL_BATCH_DIAGNOSTIC seed=" + level.getSeed()
                        + " type=" + type + " region=" + region[0] + "," + region[1]
                        + " placement=" + (placementAllowed ? "ALLOWED" : "REJECTED")
                        + " layout=" + layoutOutcome);
                samples++;
            }
        }
        return samples;
    }
}
