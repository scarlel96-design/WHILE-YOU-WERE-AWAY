package io.github.whileaway.content;

import io.github.whileaway.core.HorizonEventLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Bounded, notebook-local spatial trace. It never places a world block. */
public final class HorizonTrace {
    private static final String KEY="whileawayHorizonTrace";
    public static final int MAX_RETURN_DISTANCE=12, DEPARTURE_DISTANCE=48;
    public record Record(BlockPos origin,int turns,long seed,boolean departed){}
    private HorizonTrace(){}
    public static Record read(ItemStack book){
        var tag=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        if(!ShelterNotebook.horizonRecorded(book)||!tag.contains("Origin",Tag.TAG_LONG)
                ||!tag.contains("Turns",Tag.TAG_INT)||!tag.contains("Seed",Tag.TAG_LONG)
                ||!tag.contains("Departed",Tag.TAG_BYTE))return null;
        int turns=tag.getInt("Turns");
        if(turns<0||turns>3)return null;
        return new Record(BlockPos.of(tag.getLong("Origin")),turns,tag.getLong("Seed"),tag.getBoolean("Departed"));
    }
    public static void write(ItemStack book,Record r){
        if(r.turns()<0||r.turns()>3)throw new IllegalArgumentException("Invalid rotation");
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var entry=new CompoundTag();
            entry.putLong("Origin",r.origin().asLong());
            entry.putInt("Turns",r.turns());
            entry.putLong("Seed",r.seed());
            entry.putBoolean("Departed",r.departed());
            tag.put(KEY,entry);
        });
    }
    public static void complete(ItemStack book,BlockPos origin,int turns,long seed){
        if(ShelterNotebook.horizonRecorded(book))return;
        if(turns<0||turns>3)throw new IllegalArgumentException("Invalid rotation");
        // Commit the completion and spatial trace in one item-data update.
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var entry=new CompoundTag();
            entry.putLong("Origin",origin.asLong());
            entry.putInt("Turns",turns);
            entry.putLong("Seed",seed);
            entry.putBoolean("Departed",false);
            tag.put(KEY,entry);
            tag.putBoolean("whileawayHorizonInterval",true);
        });
    }
    public static boolean noteDeparture(ItemStack book,Record r,long seed,BlockPos pos){
        if(r==null||r.seed()!=seed||r.departed()||r.origin().distSqr(pos)<DEPARTURE_DISTANCE*DEPARTURE_DISTANCE)return false;
        write(book,new Record(r.origin(),r.turns(),r.seed(),true));
        return true;
    }
    public static boolean near(Record r,long seed,BlockPos pos){
        return r!=null&&r.seed()==seed&&r.departed()
                &&r.origin().distSqr(pos)<=MAX_RETURN_DISTANCE*MAX_RETURN_DISTANCE;
    }
    public static boolean clear(ServerLevel level,Record r){
        return r!=null&&r.seed()==level.getSeed()&&HorizonGeometry.clear(level,r.origin(),r.turns(),
                p->level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null);
    }
}
