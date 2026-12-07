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
    public static void revisedHallPreservesRotatedHazardAndEchoPath(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(20,1,2));
        var template=level.getStructureManager().get(WhileAway.id("repeated_waiting_hall_v2")).orElseThrow();
        h.assertTrue(template.placeInWorld(level,origin,origin,
                new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),
                level.getRandom(),Block.UPDATE_ALL),"revised rotated hall placed");
        var box=new net.minecraft.world.level.levelgen.structure.BoundingBox(
                origin.getX()-18,origin.getY(),origin.getZ(),
                origin.getX(),origin.getY()+8,origin.getZ()+14);
        var site=HallEchoEvents.inspect(level,box);
        h.assertTrue(site!=null&&!site.longZ(),"revised hall recognized");
        h.assertTrue(HallEchoEvents.pressureBoundaryIntact(level,site),"original warning perimeter");
        h.assertTrue(level.getBlockState(origin.offset(-9,8,7)).is(Blocks.DEEPSLATE_TILES),"roof monitor");
        h.assertTrue(level.getBlockState(origin.offset(-2,1,1)).is(Blocks.DARK_OAK_STAIRS),"seating");
        for(int x:new int[]{2,3,11,12})for(int z=1;z<18;z++)
            h.assertTrue(level.getBlockState(origin.offset(-z,1,x)).isAir(),"safe aisle");
        var changed=origin.offset(-9,4,7);
        level.setBlock(changed,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(HallEchoEvents.inspect(level,box)==null,"occupied visual path rejected");
        h.assertTrue(level.getBlockState(changed).is(Blocks.BRICKS),"player change preserved");
        h.succeed();
    }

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

    @GameTest(template="empty")
    public static void hallEchoRequiresIntactGeometryAndRecognizesEitherEnd(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(1,1,1));
        var template=level.getStructureManager().get(WhileAway.id("repeated_waiting_hall")).orElseThrow();
        h.assertTrue(template.placeInWorld(level,origin,origin,new StructurePlaceSettings(),
                level.getRandom(),Block.UPDATE_ALL),"hall placed");
        var box=new net.minecraft.world.level.levelgen.structure.BoundingBox(
                origin.getX(),origin.getY(),origin.getZ(),
                origin.getX()+14,origin.getY()+6,origin.getZ()+18);
        var site=HallEchoEvents.inspect(level,box);
        h.assertTrue(site!=null && site.longZ() && site.center().equals(origin.offset(7,0,9)),
                "actual intact hall recognized");
        h.assertTrue(HallEchoEvents.zone(site,origin.offset(7,1,1))
                ==io.github.whileaway.core.HallEchoLogic.Zone.END_A,"front entry");
        h.assertTrue(HallEchoEvents.zone(site,origin.offset(7,1,17))
                ==io.github.whileaway.core.HallEchoLogic.Zone.END_B,"back entry");
        h.assertTrue(HallEchoEvents.zone(site,origin.offset(2,1,9))
                ==io.github.whileaway.core.HallEchoLogic.Zone.APPROACH,"safe approach qualifies");
        var ceiling=origin.offset(7,4,9);
        level.setBlock(ceiling,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(HallEchoEvents.inspect(level,box)==null,"occupied visual path rejected");
        h.assertTrue(level.getBlockState(ceiling).is(Blocks.BRICKS),"user fixture remains intact");
        level.setBlock(ceiling,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        level.setBlock(origin.offset(2,1,9),Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(HallEchoEvents.inspect(level,box)==null,"obstructed bypass rejected");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void hallEchoRecognizesRotatedRealTemplate(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(20,1,2));
        var template=level.getStructureManager().get(WhileAway.id("repeated_waiting_hall")).orElseThrow();
        h.assertTrue(template.placeInWorld(level,origin,origin,
                new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),
                level.getRandom(),Block.UPDATE_ALL),"rotated hall placed");
        var box=new net.minecraft.world.level.levelgen.structure.BoundingBox(
                origin.getX()-18,origin.getY(),origin.getZ(),
                origin.getX(),origin.getY()+6,origin.getZ()+14);
        var site=HallEchoEvents.inspect(level,box);
        h.assertTrue(site!=null && !site.longZ()
                && site.center().equals(origin.offset(-9,0,7)),"rotated hall geometry recognized");
        h.assertTrue(HallEchoEvents.zone(site,origin.offset(-9,1,2))
                ==io.github.whileaway.core.HallEchoLogic.Zone.APPROACH,"rotated safe approach");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void hallPressureUsesVisiblePerimeterAndPreservesBypasses(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(1,1,1));
        var template=level.getStructureManager().get(WhileAway.id("repeated_waiting_hall")).orElseThrow();
        h.assertTrue(template.placeInWorld(level,origin,origin,new StructurePlaceSettings(),
                level.getRandom(),Block.UPDATE_ALL),"hall placed");
        var site=new HallEchoEvents.Site(origin.offset(7,0,9),true);
        h.assertTrue(HallEchoEvents.pressureBoundaryIntact(level,site),"visible perimeter intact");
        for(int x=1;x<14;x++) for(int z=0;z<19;z++) {
            var pos=origin.offset(x,1,z);
            boolean expected=x>=4&&x<=10&&z>=7&&z<=11;
            h.assertTrue(HallEchoEvents.pressureZone(site,pos)==expected,"pressure bounds "+pos);
            if(x==2||x==3||x==11||x==12)
                h.assertTrue(!HallEchoEvents.pressureZone(site,pos),"bypass excluded");
        }
        var border=origin.offset(4,0,7);
        level.setBlock(border,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!HallEchoEvents.pressureBoundaryIntact(level,site),"damaged perimeter disables pressure");
        h.assertTrue(level.getBlockState(border).is(Blocks.BRICKS),"player block remains intact");
        h.assertTrue(level.getBlockState(origin.offset(7,0,9)).is(Blocks.MAGMA_BLOCK),"magma unchanged");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void hallPressureRotatesAndRetreatResolvesVisit(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(20,1,2));
        var template=level.getStructureManager().get(WhileAway.id("repeated_waiting_hall")).orElseThrow();
        h.assertTrue(template.placeInWorld(level,origin,origin,
                new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),
                level.getRandom(),Block.UPDATE_ALL),"rotated hall placed");
        var site=new HallEchoEvents.Site(origin.offset(-9,0,7),false);
        h.assertTrue(HallEchoEvents.pressureBoundaryIntact(level,site),"rotated boundary intact");
        var danger=origin.offset(-9,1,7);
        var bypass=origin.offset(-9,1,2);
        h.assertTrue(HallEchoEvents.pressureZone(site,danger),"rotated center included");
        h.assertTrue(!HallEchoEvents.pressureZone(site,bypass),"rotated aisle excluded");
        var warning=io.github.whileaway.core.HallPressureLogic.step(
                io.github.whileaway.core.HallPressureLogic.initial(),true,
                HallEchoEvents.pressureZone(site,danger),100);
        h.assertTrue(warning.cue()==io.github.whileaway.core.HallPressureLogic.Cue.WARNING,"warning first");
        var retreat=io.github.whileaway.core.HallPressureLogic.step(warning.state(),true,
                HallEchoEvents.pressureZone(site,bypass),110);
        h.assertTrue(retreat.cue()==io.github.whileaway.core.HallPressureLogic.Cue.EVADED,"retreat resolves");
        var reenter=io.github.whileaway.core.HallPressureLogic.step(retreat.state(),true,
                HallEchoEvents.pressureZone(site,danger),150);
        h.assertTrue(reenter.cue()==io.github.whileaway.core.HallPressureLogic.Cue.NONE,"no repeat");
        h.succeed();
    }
}
