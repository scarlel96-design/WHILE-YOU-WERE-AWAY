package io.github.whileaway.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Notebook-local spatial trace. No seed, world write or campaign authority. */
public final class HorizonTrace {
    private static final String KEY="whileawayHorizonTrace";
    public static final int MAX_RETURN_DISTANCE=12, DEPARTURE_DISTANCE=48;
    public record Record(BlockPos origin,int turns,boolean departed){}
    private HorizonTrace(){}
    public static Record read(ItemStack book){
        var tag=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        if(!ShelterNotebook.horizonRecorded(book)||!tag.contains("Origin",Tag.TAG_LONG)
                ||!tag.contains("Turns",Tag.TAG_INT)||!tag.contains("Departed",Tag.TAG_BYTE))return null;
        int turns=tag.getInt("Turns");
        if(turns<0||turns>3)return null;
        return new Record(BlockPos.of(tag.getLong("Origin")),turns,tag.getBoolean("Departed"));
    }
    private static CompoundTag encode(Record r){
        if(r.turns()<0||r.turns()>3)throw new IllegalArgumentException("Invalid rotation");
        var entry=new CompoundTag();
        entry.putLong("Origin",r.origin().asLong());
        entry.putInt("Turns",r.turns());
        entry.putBoolean("Departed",r.departed());
        return entry;
    }
    public static void complete(ItemStack book,BlockPos origin,int turns){
        if(ShelterNotebook.horizonRecorded(book))return;
        var entry=encode(new Record(origin.immutable(),turns,false));
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            tag.put(KEY,entry);
            tag.putBoolean(ShelterNotebook.HORIZON_KEY,true);
        });
    }
    public static boolean noteDeparture(ItemStack book,BlockPos pos){
        var r=read(book);
        if(r==null||r.departed()||r.origin().distSqr(pos)<DEPARTURE_DISTANCE*DEPARTURE_DISTANCE)return false;
        var entry=encode(new Record(r.origin(),r.turns(),true));
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->tag.put(KEY,entry));
        return true;
    }
    public static boolean near(Record r,BlockPos pos){
        return r!=null&&r.departed()
                &&r.origin().distSqr(pos)<=MAX_RETURN_DISTANCE*MAX_RETURN_DISTANCE;
    }
    public static boolean clear(ServerLevel level,Record r){
        return r!=null&&level.dimension().equals(Level.OVERWORLD)
                &&HorizonGeometry.clear(level,r.origin(),r.turns(),
                p->level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null);
    }
}
