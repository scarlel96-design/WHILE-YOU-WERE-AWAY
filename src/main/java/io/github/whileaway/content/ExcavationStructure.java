package io.github.whileaway.content;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import io.github.whileaway.WhileAway;
import io.github.whileaway.core.ExcavationTerrain;
import java.util.HashMap;
import java.util.Optional;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

/** No runtime placement. Bound the vanilla generation candidate before accepting it. */
public final class ExcavationStructure extends Structure {
    public static final MapCodec<ExcavationStructure> CODEC=JigsawStructure.CODEC.codec()
            .fieldOf("layout").xmap(ExcavationStructure::new,s->s.layout);
    private final JigsawStructure layout;
    public ExcavationStructure(JigsawStructure layout){
        super(layout.getModifiedStructureSettings());this.layout=layout;
    }
    private record Evaluation(Optional<GenerationStub> point,String outcome){}
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c){return evaluate(c).point();}
    public String diagnosticOutcome(GenerationContext c){
        var result=evaluate(c);
        if(result.point().isEmpty())return result.outcome();
        var p=result.point().orElseThrow().position();
        var biome=c.chunkGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(p.getX()),
                QuartPos.fromBlock(p.getY()),QuartPos.fromBlock(p.getZ()),c.randomState().sampler());
        return c.validBiome().test(biome)?"ACCEPTED":"BIOME_REJECTED";
    }
    private Evaluation evaluate(GenerationContext c){
        var candidate=layout.findGenerationPoint(c);
        if(candidate.isEmpty())return new Evaluation(Optional.empty(),"LAYOUT_EMPTY");
        var builder=candidate.orElseThrow().getPiecesBuilder();
        var pieces=builder.build().pieces();
        if(pieces.size()!=1)return new Evaluation(Optional.empty(),"PIECE_COUNT");
        var box=pieces.getFirst().getBoundingBox();
        var columns=new HashMap<Long,NoiseColumn>();
        var biomeRisk=new HashMap<net.minecraft.core.BlockPos,Boolean>();
        var original=new ExcavationTerrain.Origin(box.minX(),box.minY(),box.minZ());
        var anchor=candidate.orElseThrow().position();
        var result=ExcavationTerrain.select(original,
                box.getXSpan(),box.getYSpan(),box.getZSpan(),c.chunkPos().x,c.chunkPos().z,(x,y,z)->{
            if(y<c.heightAccessor().getMinBuildHeight()||y>=c.heightAccessor().getMaxBuildHeight())
                return ExcavationTerrain.Cell.OTHER;
            var column=columns.computeIfAbsent(ChunkPos.asLong(x,z),key->c.chunkGenerator().getBaseColumn(
                    x,z,c.heightAccessor(),c.randomState()));
            var state=column.getBlock(y);
            if(!state.getFluidState().isEmpty())return ExcavationTerrain.Cell.OTHER;
            return state.isAir()?ExcavationTerrain.Cell.AIR:DeepEchoSpace.rock(state)
                    ?ExcavationTerrain.Cell.ROCK:ExcavationTerrain.Cell.OTHER;
        },p->{
            var moved=anchor.offset(p.x()-original.x(),p.y()-original.y(),p.z()-original.z());
            var biome=c.chunkGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(moved.getX()),
                    QuartPos.fromBlock(moved.getY()),QuartPos.fromBlock(moved.getZ()),c.randomState().sampler());
            return c.validBiome().test(biome)&&ExcavationTerrain.localBiomeSafe(p,box.getXSpan(),box.getZSpan(),
                    (qx,qy,qz)->biomeRisk.computeIfAbsent(new net.minecraft.core.BlockPos(qx,qy,qz),key->
                        !c.chunkGenerator().getBiomeSource().getNoiseBiome(qx,qy,qz,c.randomState().sampler()).is(Biomes.LUSH_CAVES)));
        });
        if(result.origin()==null)return new Evaluation(Optional.empty(),result.outcome().name());
        var p=result.origin();
        int dx=p.x()-original.x(),dy=p.y()-original.y(),dz=p.z()-original.z();
        // Translate the existing single rigid piece once. Keep its chosen rotation.
        if(dx!=0||dy!=0||dz!=0)pieces.getFirst().move(dx,dy,dz);
        return new Evaluation(Optional.of(new GenerationStub(anchor.offset(dx,dy,dz),Either.right(builder))),"ACCEPTED");
    }
    @Override public StructureType<?> type(){return WhileAway.EXCAVATION_SITE.get();}
}
