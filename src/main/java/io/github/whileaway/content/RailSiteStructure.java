package io.github.whileaway.content;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import io.github.whileaway.WhileAway;
import net.minecraft.core.QuartPos;
import io.github.whileaway.core.RailTerrainPolicy;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

/** Skip wet or steep rail-site candidates before any block placement. */
public final class RailSiteStructure extends Structure {
    public static final MapCodec<RailSiteStructure> CODEC=JigsawStructure.CODEC.codec()
        .fieldOf("layout").xmap(RailSiteStructure::new,site->site.layout);
    private final JigsawStructure layout;

    public RailSiteStructure(JigsawStructure layout){
        super(layout.getModifiedStructureSettings());
        this.layout=layout;
    }

    private record Evaluation(Optional<GenerationStub> point, String outcome) {}

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context){
        return evaluate(context).point();
    }

    /** Replay the same layout and terrain decision in a fresh diagnostic context. */
    public String diagnosticOutcome(GenerationContext context){
        var result = evaluate(context);
        if (result.point().isEmpty()) return result.outcome();
        var pos = result.point().orElseThrow().position();
        var biome = context.chunkGenerator().getBiomeSource().getNoiseBiome(
                QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()),
                QuartPos.fromBlock(pos.getZ()), context.randomState().sampler());
        return context.validBiome().test(biome) ? "ACCEPTED" : "BIOME_REJECTED";
    }

    private Evaluation evaluate(GenerationContext context){
        var candidate=layout.findGenerationPoint(context);
        if(candidate.isEmpty())return new Evaluation(Optional.empty(),"LAYOUT_EMPTY");
        var builder=candidate.orElseThrow().getPiecesBuilder();
        var pieces=builder.build().pieces();
        // These two sites use one bounded template, not an expanding rail network.
        if(pieces.size()!=1)return new Evaluation(Optional.empty(),"PIECE_COUNT");
        var box=pieces.getFirst().getBoundingBox();
        var assessment=terrainAssessment(box,
            (x,z)->context.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState()),
            (x,z)->context.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,context.heightAccessor(),context.randomState()));
        if(!assessment.accepted())return new Evaluation(Optional.empty(),assessment.outcome().name());
        // Reuse the chosen rotation and pieces. Do not consume the layout RNG twice.
        return new Evaluation(Optional.of(new GenerationStub(candidate.orElseThrow().position(),Either.right(builder))),"ACCEPTED");
    }

    public static RailTerrainPolicy.Assessment terrainAssessment(
            BoundingBox box, IntBinaryOperator surface, IntBinaryOperator solidFloor) {
        return RailTerrainPolicy.assess(
            box.minX(), box.minZ(), box.getXSpan(), box.getZSpan(), surface, solidFloor);
    }

    public static boolean terrainFits(
            BoundingBox box, IntBinaryOperator surface, IntBinaryOperator solidFloor) {
        return terrainAssessment(box, surface, solidFloor).accepted();
    }

    @Override public StructureType<?> type(){return WhileAway.RAIL_SITE.get();}
}
