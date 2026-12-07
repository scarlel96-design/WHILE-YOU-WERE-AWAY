package io.github.whileaway.content;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
    public static final MapCodec<RailSiteStructure> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            JigsawStructure.CODEC.codec().fieldOf("layout").forGetter(s->s.layout),
            Codec.BOOL.optionalFieldOf("search_nearby",false).forGetter(s->s.searchNearby)
    ).apply(i,RailSiteStructure::new));
    private final JigsawStructure layout;
    private final boolean searchNearby;

    public RailSiteStructure(JigsawStructure layout){this(layout,false);}
    public RailSiteStructure(JigsawStructure layout,boolean searchNearby){
        super(layout.getModifiedStructureSettings());
        this.layout=layout;
        this.searchNearby=searchNearby;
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
        var surfaceCache=new java.util.HashMap<Long,Integer>();
        var floorCache=new java.util.HashMap<Long,Integer>();
        IntBinaryOperator surface=(x,z)->surfaceCache.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(x,z),
                key->context.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,context.heightAccessor(),context.randomState()));
        IntBinaryOperator floor=(x,z)->floorCache.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(x,z),
                key->context.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,context.heightAccessor(),context.randomState()));
        var anchor=candidate.orElseThrow().position();
        var assessment=terrainAssessment(box,surface,floor);
        if(!searchNearby){
            if(!assessment.accepted())return new Evaluation(Optional.empty(),assessment.outcome().name());
            return new Evaluation(Optional.of(new GenerationStub(anchor,Either.right(builder))),"ACCEPTED");
        }
        // Keep all original protection checks. Do not move a valid original.
        int cx=box.getCenter().getX(),cz=box.getCenter().getZ();
        int originalHeight=surface.applyAsInt(cx,cz);
        RailTerrainPolicy.OffsetGate gate=(dx,dz)->{
                    int dy=surface.applyAsInt(cx+dx,cz+dz)-originalHeight;
                    if(Math.abs(dy)>8||box.minY()+dy<context.heightAccessor().getMinBuildHeight()
                            ||box.maxY()+dy>=context.heightAccessor().getMaxBuildHeight())return false;
                    var p=anchor.offset(dx,dy,dz);
                    if((p.getX()>>4)!=(anchor.getX()>>4)||(p.getZ()>>4)!=(anchor.getZ()>>4))return false;
                    var biome=context.chunkGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(p.getX()),
                            QuartPos.fromBlock(p.getY()),QuartPos.fromBlock(p.getZ()),context.randomState().sampler());
                    return context.validBiome().test(biome);
                };
        var choice=RailTerrainPolicy.search(box.minX(),box.minZ(),box.getXSpan(),box.getZSpan(),surface,floor,gate);
        if(choice==null)choice=RailTerrainPolicy.searchDense(box.minX(),box.minZ(),box.getXSpan(),box.getZSpan(),surface,floor,
                (dx,dz)->RailTerrainPolicy.withinOriginalChunks(box.minX(),box.minZ(),box.getXSpan(),box.getZSpan(),dx,dz)
                        &&gate.allows(dx,dz));
        if(choice==null)return new Evaluation(Optional.empty(),assessment.accepted()?"BIOME_REJECTED":assessment.outcome().name());
        int dx=choice.dx(),dz=choice.dz(),dy=surface.applyAsInt(cx+dx,cz+dz)-originalHeight;
        if(dx!=0||dy!=0||dz!=0)pieces.getFirst().move(dx,dy,dz);
        return new Evaluation(Optional.of(new GenerationStub(anchor.offset(dx,dy,dz),Either.right(builder))),"ACCEPTED");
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
