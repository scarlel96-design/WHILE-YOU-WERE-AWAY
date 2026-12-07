package io.github.whileaway;
import io.github.whileaway.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder(WhileAway.ID)
@PrefixGameTestTemplate(false)
public final class TransferGameTests {
    @GameTest(template="empty")
    public static void rotatedTransferRecordsAndMarkers(GameTestHelper h){
        var l=h.getLevel();var o=h.absolutePos(new BlockPos(18,1,2));
        var template=l.getStructureManager().get(WhileAway.id("transfer_station")).orElseThrow();
        h.assertTrue(template.placeInWorld(l,o,o,new StructurePlaceSettings().setRotation(Rotation.CLOCKWISE_90),l.getRandom(),Block.UPDATE_ALL),"placed");
        var s=TransferObservation.inspect(l,new BoundingBox(o.getX()-12,o.getY(),o.getZ(),o.getX(),o.getY()+8,o.getZ()+14));
        h.assertTrue(s!=null&&s.turns()==1,"rotated transfer");
        var b=new ItemStack(WhileAway.RAIL_SURVEY_KIT.get());
        h.assertTrue(!TransferNotebook.record(new ItemStack(Items.BOOK),s,1),"wrong item");
        TransferNotebook.record(b,s,4);TransferNotebook.record(b,s,1);
        h.assertTrue(!TransferNotebook.recheck(l,b,s,1),"incomplete records");
        TransferNotebook.record(b,s,2);
        h.assertTrue(TransferNotebook.recheck(l,b,s,2),"exit first");
        var marker=s.entry();l.setBlock(marker,Blocks.BRICKS.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(!TransferNotebook.recheck(l,b,s,1)&&l.getBlockState(marker).is(Blocks.BRICKS),"changed marker preserved");
        l.setBlock(marker,Blocks.BLUE_TERRACOTTA.defaultBlockState(),Block.UPDATE_ALL);
        h.assertTrue(TransferNotebook.recheck(l,b,s,1)&&TransferNotebook.completed(b.copy()).equals(s),"both markers");
        h.assertTrue(!TransferNotebook.recheck(l,b,s,1)&&!TransferNotebook.independent(b),"no duplicate or false cross-link");
        TransferNotebook.record(b,new TransferObservation.Site(o.offset(256,0,0),0),1);
        h.assertTrue(TransferNotebook.completed(b)==null,"source replacement");h.succeed();
    }
}
