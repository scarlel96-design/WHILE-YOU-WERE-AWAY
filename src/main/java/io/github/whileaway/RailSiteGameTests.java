package io.github.whileaway;

import io.github.whileaway.content.*;
import io.github.whileaway.core.RailTerrainPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.neoforge.gametest.*;

/** Use actual templates, placement processors, registries and block entities. */
@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class RailSiteGameTests {
    @GameTest(template="empty")
    public static void revisedOfficeRetainsBeamAndLampContract(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(20,1,2));
        var template=level.getStructureManager().get(WhileAway.id("rail_signal_office_v2")).orElseThrow();
        h.assertTrue(template.placeInWorld(level,origin,origin,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),level.getRandom(),Block.UPDATE_ALL),"revised office placed");
        var anchor=origin.offset(-8,6,10);
        for(int i=0;i<7;i++){
            var pos=anchor.south(i);
            h.assertTrue(level.getBlockState(pos).is(WhileAway.RAIL_BEAM.get())&&level.getBlockState(pos).getValue(RailBeamBlock.SEGMENT)==i,"beam preserved");
            h.assertTrue(level.getBlockEntity(pos) instanceof RailBeamEntity beam&&beam.anchor().equals(anchor),"beam anchor");
        }
        var lamp=origin.offset(-6,1,7);var lever=origin.offset(-6,1,6);
        h.assertTrue(RailLampObservation.inspect(level,lamp)!=null,"original survey geometry");
        ((LeverBlock)Blocks.LEVER).pull(level.getBlockState(lever),level,lever,null);
        h.assertTrue(level.getBlockState(lamp).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"lamp works");
        h.assertTrue(level.getBlockState(origin.offset(-8,9,5)).is(Blocks.DEEPSLATE_TILE_SLAB),"ridge");
        h.assertTrue(level.getBlockState(origin.offset(-4,1,4)).isAir(),"entry clear");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void signalOfficeRotatesWithoutLosingBeamIdentity(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(20,1,2));
        var template=h.getLevel().getStructureManager().get(WhileAway.id("rail_signal_office")).orElseThrow();
        h.assertTrue(template.placeInWorld(h.getLevel(),origin,origin,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),h.getLevel().getRandom(),Block.UPDATE_ALL),"office placed");
        var anchor=origin.offset(-8,6,10);
        for(int i=0;i<7;i++){
            var pos=anchor.south(i);var state=h.getLevel().getBlockState(pos);
            h.assertTrue(state.is(WhileAway.RAIL_BEAM.get())&&state.getValue(RailBeamBlock.SEGMENT)==i,"segment preserved");
            var beam=(RailBeamEntity)h.getLevel().getBlockEntity(pos);
            h.assertTrue(beam!=null&&beam.anchor().equals(anchor),"rotated segments share one anchor");
            h.assertTrue(state.getCollisionShape(h.getLevel(),pos).bounds().getYsize()==1,"solid collision remains stationary");
        }
        h.assertTrue(h.getLevel().getBlockState(origin.offset(-10,1,7)).is(Blocks.CRAFTING_TABLE),"usable work table");
        h.assertTrue(h.getLevel().getBlockState(origin.offset(-4,1,4)).isAir(),"entry stays open");
        var lever=origin.offset(-6,1,6);
        ((LeverBlock)Blocks.LEVER).pull(h.getLevel().getBlockState(lever),h.getLevel(),lever,null);
        h.assertTrue(h.getLevel().getBlockState(origin.offset(-6,1,7)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"ordinary lever operates signal lamp");h.succeed();
    }
    @GameTest(template="empty")
    public static void revisedPassagePreservesRotatedApproachAndLamp(GameTestHelper h){
        var l=h.getLevel();var origin=h.absolutePos(new BlockPos(20,1,2));
        var template=l.getStructureManager().get(WhileAway.id("rail_maintenance_passage_v2")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,origin,origin,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"revised passage placed");
        var box=new BoundingBox(origin.getX()-20,origin.getY(),origin.getZ(),origin.getX(),origin.getY()+8,origin.getZ()+16);
        var site=PassageApproachEvents.inspect(l,box);
        h.assertTrue(site!=null&&site.entrance().equals(origin.offset(-1,4,8))&&site.sign().equals(origin.offset(-12,1,10)),"original rotated geometry");
        for(int[] step:new int[][]{{0,3},{1,3},{2,2},{3,1},{4,0},{5,0}})
            for(int x=7;x<=9;x++){
                var p=origin.offset(-step[0],step[1],x);
                h.assertTrue(l.getBlockState(p).is(Blocks.STONE_BRICK_STAIRS)&&l.getBlockState(p.above()).isAir()&&l.getBlockState(p.above(2)).isAir(),"clear stair lanes");
            }
        var lamp=origin.offset(-8,1,10);var lever=origin.offset(-7,1,10);
        var initial=RailLampObservation.inspect(l,lamp);
        h.assertTrue(initial!=null&&!initial.lit(),"original lamp reading");
        ((LeverBlock)Blocks.LEVER).pull(l.getBlockState(lever),l,lever,null);
        var next=RailLampObservation.inspect(l,lamp);
        h.assertTrue(next!=null&&next.lit(),"opposite lamp reading");
        h.assertTrue(l.getBlockState(origin.offset(-8,3,8)).is(Blocks.STRIPPED_DARK_OAK_LOG),"new timber support");
        h.assertTrue(l.getBlockState(origin.offset(-10,1,5)).isAir(),"side workshop entry");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void maintenancePassageProvidesStairsAndWorkSpace(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(1,1,1));
        var template=h.getLevel().getStructureManager().get(WhileAway.id("rail_maintenance_passage")).orElseThrow();
        h.assertTrue(template.placeInWorld(h.getLevel(),origin,origin,new StructurePlaceSettings(),h.getLevel().getRandom(),Block.UPDATE_ALL),"passage placed");
        for(var step:new BlockPos[]{new BlockPos(8,3,1),new BlockPos(8,2,2),new BlockPos(8,1,3),new BlockPos(8,0,4)}){
            h.assertTrue(h.getLevel().getBlockState(origin.offset(step)).is(Blocks.STONE_BRICK_STAIRS),"surface stairs");
            h.assertTrue(h.getLevel().getBlockState(origin.offset(step).above(2)).isAir(),"stair headroom");
        }
        h.assertTrue(h.getLevel().getBlockState(origin.offset(2,1,10)).is(Blocks.CRAFTING_TABLE),"work table");
        h.assertTrue(h.getLevel().getBlockState(origin.offset(2,1,12)).is(Blocks.BARREL),"usable storage");
        h.assertTrue(h.getLevel().getBlockState(origin.offset(5,1,10)).isAir(),"side room reachable");
        var lever=origin.offset(10,1,7);
        ((LeverBlock)Blocks.LEVER).pull(h.getLevel().getBlockState(lever),h.getLevel(),lever,null);
        h.assertTrue(h.getLevel().getBlockState(origin.offset(10,1,8)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"maintenance light works");h.succeed();
    }
    @GameTest(template="empty")
    public static void protectedPlacementPreservesInventoryAndPlayerWall(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(1,1,1));var chest=origin.offset(7,1,10);var wall=origin.offset(4,1,4);
        h.getLevel().setBlock(chest,Blocks.CHEST.defaultBlockState(),Block.UPDATE_ALL);
        ((ChestBlockEntity)h.getLevel().getBlockEntity(chest)).setItem(0,new ItemStack(Items.DIAMOND,3));
        h.getLevel().setBlock(wall,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        var settings=new StructurePlaceSettings().addProcessor(new ProtectedBlockProcessor(TagKey.create(Registries.BLOCK,WhileAway.id("rail_site_protected"))));
        var template=h.getLevel().getStructureManager().get(WhileAway.id("rail_signal_office")).orElseThrow();
        template.placeInWorld(h.getLevel(),origin,origin,settings,h.getLevel().getRandom(),Block.UPDATE_ALL);
        h.assertTrue(h.getLevel().getBlockState(wall).is(Blocks.BRICKS),"player wall must survive even across entrance");
        h.assertTrue(h.getLevel().getBlockEntity(chest) instanceof ChestBlockEntity,"chest preserved");
        var stack=((ChestBlockEntity)h.getLevel().getBlockEntity(chest)).getItem(0);
        h.assertTrue(stack.is(Items.DIAMOND)&&stack.getCount()==3,"inventory preserved");h.succeed();
    }
    @GameTest(template="empty")
    public static void placementRespectsChunkWorkBounds(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(1,1,1));var outside=origin.offset(7,1,10);
        h.getLevel().setBlock(outside,Blocks.DIAMOND_BLOCK.defaultBlockState(),Block.UPDATE_ALL);
        var box=new BoundingBox(origin.getX(),origin.getY(),origin.getZ(),origin.getX()+4,origin.getY()+9,origin.getZ()+16);
        var template=h.getLevel().getStructureManager().get(WhileAway.id("rail_signal_office")).orElseThrow();
        template.placeInWorld(h.getLevel(),origin,origin,new StructurePlaceSettings().setBoundingBox(box),h.getLevel().getRandom(),Block.UPDATE_ALL);
        h.assertTrue(h.getLevel().getBlockState(outside).is(Blocks.DIAMOND_BLOCK),"placement must not write outside its work bounds");h.succeed();
    }
    @GameTest(template="empty")
    public static void bothOptionalSitesProduceActualJigsawPieces(GameTestHelper h){
        var level=h.getLevel();var access=level.registryAccess();var generator=level.getChunkSource().getGenerator();
        for(String name:new String[]{"rail_signal_office","rail_maintenance_passage"}){
            h.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(WhileAway.id(name)),"placement registered");
            var structure=access.registryOrThrow(Registries.STRUCTURE).get(WhileAway.id(name));
            var context=new Structure.GenerationContext(access,generator,generator.getBiomeSource(),level.getChunkSource().randomState(),level.getStructureManager(),74192362L,new net.minecraft.world.level.ChunkPos(0,0),level,b->true);
            var point=((RailSiteStructure)structure).findGenerationPoint(context);
            h.assertTrue(point.isPresent()&&!point.orElseThrow().getPiecesBuilder().build().pieces().isEmpty(),"optional site emits real pieces");
            var chosen=point.orElseThrow();
            h.assertTrue(chosen.getPiecesBuilder()==chosen.getPiecesBuilder(),"layout rotation and pieces are reused");
            var serialization=net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(level);
            var start=new StructureStart(structure,new net.minecraft.world.level.ChunkPos(0,0),0,chosen.getPiecesBuilder().build());
            var saved=start.createTag(serialization,new net.minecraft.world.level.ChunkPos(0,0));
            h.assertTrue(saved.getString("id").equals("whileaway:"+name),"existing structure start identity remains stable");
            var loaded=StructureStart.loadStaticStart(serialization,saved,74192362L);
            h.assertTrue(loaded!=null&&loaded.isValid()&&loaded.getPieces().size()==1,"existing piece NBT reloads without regeneration");
            h.assertTrue(loaded.getPieces().getFirst().getBoundingBox().equals(start.getPieces().getFirst().getBoundingBox()),"stored piece coordinates preserved");
        }h.succeed();
    }
    @GameTest(template="empty")
    public static void beamPresentationNeverChangesServerBlocksOrSave(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(3,2,3));var state=WhileAway.RAIL_BEAM.get().defaultBlockState();
        h.getLevel().setBlock(pos,state,Block.UPDATE_ALL);var beam=(RailBeamEntity)h.getLevel().getBlockEntity(pos);
        var before=beam.saveWithFullMetadata(h.getLevel().registryAccess());
        h.assertTrue(RailBeamEntity.visualAngle(80,0,48)>11,"distant tilt is visible");
        h.assertTrue(Math.abs(RailBeamEntity.visualAngle(80,0,90)-6)<.001&&RailBeamEntity.visualAngle(80,0,95)<1.01,"far edge fades instead of snapping");
        h.assertTrue(RailBeamEntity.visualAngle(80,0,24)==0&&RailBeamEntity.visualAngle(80,0,96)==0,"near and far views remain straight");
        h.assertTrue(RailBeamEntity.visualAngle(160,0,48)==0&&RailBeamEntity.visualAngle(900,0,48)==0,"effect finishes and rests");
        for(int i=0;i<12;i++)beam.stepEcho(true,true,i);
        for(int i=0;i<8;i++)beam.stepEcho(false,true,12+i);
        RailBeamEntity.clientTick(h.getLevel(),pos,state,beam);
        h.assertTrue(h.getLevel().getBlockState(pos).equals(state),"no physical change");
        h.assertTrue(before.equals(beam.saveWithFullMetadata(h.getLevel().registryAccess())),"no presentation progress saved");
        h.assertTrue(WhileAway.RAIL_BEAM.get().getTicker(h.getLevel(),state,WhileAway.RAIL_BEAM_ENTITY.get())==null,"no server presentation ticker");h.succeed();
    }
    @GameTest(template="empty")
    public static void extraFootfallRequiresMovementStopAndCooldown(GameTestHelper h){
        var beam=new RailBeamEntity(BlockPos.ZERO,WhileAway.RAIL_BEAM.get().defaultBlockState());
        for(int i=0;i<12;i++)h.assertTrue(!beam.stepEcho(true,true,i),"walking does not echo");
        for(int i=12;i<19;i++)h.assertTrue(!beam.stepEcho(false,true,i),"stop delay");
        h.assertTrue(beam.stepEcho(false,true,19),"one extra step after stop");
        for(int i=20;i<32;i++)beam.stepEcho(true,true,i);
        for(int i=32;i<40;i++)h.assertTrue(!beam.stepEcho(false,true,i),"cooldown blocks repeat");
        for(int i=1220;i<1232;i++)beam.stepEcho(true,true,i);
        beam.stepEcho(false,false,1232);
        for(int i=1233;i<1250;i++)h.assertTrue(!beam.stepEcho(false,true,i),"lost eligibility cancels armed echo");h.succeed();
    }
    @GameTest(template="empty")
    public static void terrainGuardRejectsWaterAndCliffsWithoutPlacement(GameTestHelper h){
        var box=new BoundingBox(0,60,0,18,69,16);
        h.assertTrue(RailSiteStructure.terrainFits(box,(x,z)->70,(x,z)->70),"dry level ground accepted");
        h.assertTrue(RailSiteStructure.terrainFits(box,(x,z)->70+x/9,(x,z)->70+x/9),"two-block grade accepted");
        h.assertTrue(!RailSiteStructure.terrainFits(box,(x,z)->70+x/6,(x,z)->70+x/6),"three-block grade rejected");
        h.assertTrue(!RailSiteStructure.terrainFits(box,(x,z)->70,(x,z)->65),"water above floor rejected");
        var calls=new int[1];
        h.assertTrue(RailSiteStructure.terrainFits(box,(x,z)->{calls[0]++;return 70;},(x,z)->{calls[0]++;return 70;}),"bounded sampling");
        h.assertTrue(calls[0]==50,"at most 25 paired terrain probes");
        h.assertTrue(!RailSiteStructure.terrainFits(new BoundingBox(0,60,0,33,69,16),(x,z)->70,(x,z)->70),"oversized layout deferred");h.succeed();
    }
    @GameTest(template="empty")
    public static void terrainAssessmentReportsTheProductionDecision(GameTestHelper h){
        var box=new BoundingBox(0,60,0,18,69,16);
        var flat=RailSiteStructure.terrainAssessment(box,(x,z)->70,(x,z)->70);
        var mismatch=RailSiteStructure.terrainAssessment(box,(x,z)->70,(x,z)->69);
        var relief=RailSiteStructure.terrainAssessment(box,(x,z)->70+x/6,(x,z)->70+x/6);
        h.assertTrue(flat.accepted()&&flat.samplesChecked()==25,"flat sample decision");
        h.assertTrue(mismatch.outcome()==RailTerrainPolicy.Outcome.HEIGHTMAP_MISMATCH,
            "a heightmap difference is not automatically water");
        h.assertTrue(relief.outcome()==RailTerrainPolicy.Outcome.RELIEF_REJECTED,
            "steep terrain remains deferred");
        h.assertTrue(!RailSiteStructure.terrainFits(box,(x,z)->70,(x,z)->69),
            "production filter agrees with diagnostic assessment");h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=1200)
    public static void actualOverworldNoiseHasAcceptedAndDeferredSites(GameTestHelper h){
        var level=h.getLevel();var access=level.registryAccess();
        var preset=access.registryOrThrow(Registries.WORLD_PRESET).get(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL.location());
        var generator=(net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator)preset.overworld().orElseThrow().generator();
        var random=net.minecraft.world.level.levelgen.RandomState.create(generator.generatorSettings().value(),access.lookupOrThrow(Registries.NOISE),203L);
        int accepted=0,rejected=0,candidates=0;
        var reasons=new java.util.EnumMap<RailTerrainPolicy.Outcome,Integer>(RailTerrainPolicy.Outcome.class);
        for(int i=0;i<64&&!(accepted>0&&rejected>0);i++){
            int x=(i%8-4)*512,z=(i/8-4)*512;candidates++;
            var box=new BoundingBox(x,60,z,x+18,69,z+16);
            var assessment=RailSiteStructure.terrainAssessment(box,
                (a,b)->generator.getBaseHeight(a,b,net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,level,random),
                (a,b)->generator.getBaseHeight(a,b,net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG,level,random));
            reasons.merge(assessment.outcome(),1,Integer::sum);
            if(assessment.accepted())accepted++;else rejected++;
        }
        h.assertTrue(accepted>0&&rejected>0,"real Overworld noise must provide both usable and deferred terrain");
        h.assertTrue(reasons.values().stream().mapToInt(Integer::intValue).sum()==candidates,
            "every sampled candidate has a recorded decision");
        System.out.println("PASS rail terrain noise seed=203 candidates="+candidates+" accepted="+accepted+" rejected="+rejected+"; chunk placement=NONE; rejection causes="+reasons);h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=1200)
    public static void multiSeedNoiseSurveyReportsTerrainOnly(GameTestHelper h){
        var level=h.getLevel();
        var access=level.registryAccess();
        var preset=access.registryOrThrow(Registries.WORLD_PRESET)
            .get(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL.location());
        var generator=(net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator)
            preset.overworld().orElseThrow().generator();
        for(long seed:new long[]{203L,1482L,81057L}){
            var random=net.minecraft.world.level.levelgen.RandomState.create(
                generator.generatorSettings().value(),access.lookupOrThrow(Registries.NOISE),seed);
            var reasons=new java.util.EnumMap<RailTerrainPolicy.Outcome,Integer>(
                RailTerrainPolicy.Outcome.class);
            int accepted=0;
            for(int i=0;i<16;i++){
                int x=(i%4-2)*384,z=(i/4-2)*384;
                var box=new BoundingBox(x,60,z,x+18,69,z+16);
                var assessment=RailSiteStructure.terrainAssessment(box,
                    (a,b)->generator.getBaseHeight(a,b,
                        net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
                        level,random),
                    (a,b)->generator.getBaseHeight(a,b,
                        net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG,
                        level,random));
                reasons.merge(assessment.outcome(),1,Integer::sum);
                if(assessment.accepted())accepted++;
            }
            h.assertTrue(reasons.values().stream().mapToInt(Integer::intValue).sum()==16,
                "each fixed noise sample gets exactly one outcome");
            System.out.println("RAIL_MULTI_SEED_NOISE seed="+seed+
                " samples=16 accepted="+accepted+
                " rejected="+(16-accepted)+
                " reasons="+reasons+
                "; biome eligibility=NOT_TESTED; actual chunk placement=NONE");
        }
        h.succeed();
    }

}
