package io.github.whileaway;

import io.github.whileaway.content.RailSiteStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProtectedBlockProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class LiminalHallGameTests {
    @GameTest(template="empty")
    public static void repeatedHallHasVisibleHazardAndIndependentSafeRoutes(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(1,1,1));
        var template = level.getStructureManager().get(WhileAway.id("repeated_waiting_hall")).orElseThrow();
        h.assertTrue(template.placeInWorld(level, origin, origin, new StructurePlaceSettings(),
                level.getRandom(), Block.UPDATE_ALL), "hall template placed");
        for (int z=8; z<=10; z++) for (int x=5; x<=9; x++) {
            h.assertTrue(level.getBlockState(origin.offset(x,0,z)).is(Blocks.MAGMA_BLOCK),
                    "visible vanilla hot floor");
            h.assertTrue(level.getBlockState(origin.offset(x,1,z)).isAir(), "hazard not hidden");
        }
        for (int x : new int[]{2,3,11,12}) for (int z=1; z<18; z++) {
            h.assertTrue(level.getBlockState(origin.offset(x,0,z)).is(Blocks.POLISHED_ANDESITE),
                    "safe bypass floor");
            h.assertTrue(level.getBlockState(origin.offset(x,1,z)).isAir()
                    && level.getBlockState(origin.offset(x,2,z)).isAir(), "bypass headroom");
        }
        for (int z : new int[]{0,18}) for(int x=6;x<=8;x++) {
            h.assertTrue(level.getBlockState(origin.offset(x,1,z)).isAir()
                    && level.getBlockState(origin.offset(x,2,z)).isAir(), "two open exits");
        }
        for (int z : new int[]{4,12}) {
            var sign = level.getBlockEntity(origin.offset(5,2,z));
            h.assertTrue(sign instanceof SignBlockEntity, "repeated room sign exists");
            h.assertTrue(((SignBlockEntity)sign).getFrontText().getMessage(0,false).getString().equals("02"),
                    "both rooms carry identical numbers");
        }
        for (var pos : new BlockPos[]{new BlockPos(4,2,7),new BlockPos(10,2,11)}) {
            var sign=level.getBlockEntity(origin.offset(pos));
            h.assertTrue(sign instanceof SignBlockEntity
                    && ((SignBlockEntity)sign).getFrontText().getMessage(2,false).getString().equals("HOT FLOOR"),
                    "warning visible on either approach");
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void repeatedHallRotationAndProtectionPreserveExistingBlocks(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(20,1,2));
        var template=level.getStructureManager().get(WhileAway.id("repeated_waiting_hall")).orElseThrow();
        var chest=origin.offset(-9,1,1);
        var wall=origin.offset(-8,1,7);
        level.setBlock(chest,Blocks.CHEST.defaultBlockState(),Block.UPDATE_ALL);
        ((ChestBlockEntity)level.getBlockEntity(chest)).setItem(0,new ItemStack(Items.DIAMOND,3));
        level.setBlock(wall,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        var settings=new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90)
                .addProcessor(new ProtectedBlockProcessor(TagKey.create(Registries.BLOCK,WhileAway.id("rail_site_protected"))));
        h.assertTrue(template.placeInWorld(level,origin,origin,settings,level.getRandom(),Block.UPDATE_ALL),
                "rotated hall placed");
        h.assertTrue(level.getBlockState(wall).is(Blocks.BRICKS),"existing wall preserved");
        h.assertTrue(level.getBlockEntity(chest) instanceof ChestBlockEntity,"existing chest preserved");
        var stack=((ChestBlockEntity)level.getBlockEntity(chest)).getItem(0);
        h.assertTrue(stack.is(Items.DIAMOND)&&stack.getCount()==3,"inventory preserved");
        h.assertTrue(level.getBlockState(origin.offset(-9,0,7)).is(Blocks.MAGMA_BLOCK),"hazard rotates");
        h.assertTrue(level.getBlockState(origin.offset(-9,0,2)).is(Blocks.POLISHED_ANDESITE),"safe aisle rotates");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void repeatedHallHasIndependentRegisteredPlacement(GameTestHelper h) {
        var level=h.getLevel();
        var access=level.registryAccess();
        var id=WhileAway.id("repeated_waiting_hall");
        h.assertTrue(access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(id),"hall set registered");
        var structure=access.registryOrThrow(Registries.STRUCTURE).get(id);
        h.assertTrue(structure instanceof RailSiteStructure,"bounded terrain policy retained");
        var generator=level.getChunkSource().getGenerator();
        var context=new Structure.GenerationContext(access,generator,generator.getBiomeSource(),
                level.getChunkSource().randomState(),level.getStructureManager(),74192364L,
                new ChunkPos(0,0),level,b->true);
        var point=((RailSiteStructure)structure).findGenerationPoint(context);
        h.assertTrue(point.isPresent()&&point.orElseThrow().getPiecesBuilder().build().pieces().size()==1,
                "independent hall emits one bounded piece");
        h.succeed();
    }
}
