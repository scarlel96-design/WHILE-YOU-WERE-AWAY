package io.github.whileaway.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Three independent records from one depot. No campaign authority or inventory grants. */
public final class LostPropertyNotebook {
    private static final String KEY="whileawayLostPropertyDepot";
    private LostPropertyNotebook(){}
    private static CompoundTag entry(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    private static boolean valid(CompoundTag t){
        return t.contains("Origin",Tag.TAG_LONG)&&t.contains("Rotation",Tag.TAG_INT)
                &&t.contains("Flags",Tag.TAG_INT)&&t.getInt("Rotation")>=0&&t.getInt("Rotation")<4
                &&t.getInt("Flags")>=1&&t.getInt("Flags")<=7;
    }
    public static int flags(ItemStack stack,LostPropertyObservation.Site s){
        var t=entry(stack);
        return s!=null&&valid(t)&&t.getLong("Origin")==s.origin().asLong()
                &&t.getInt("Rotation")==s.turns()?t.getInt("Flags"):0;
    }
    public static boolean record(ItemStack stack,LostPropertyObservation.Site s,int fact){
        if(s==null||s.turns()<0||s.turns()>3||(fact!=1&&fact!=2&&fact!=4))return false;
        int before=flags(stack,s),after=before|fact;
        if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            tag.remove("whileawayLedgerAudit");
            var t=new CompoundTag();t.putLong("Origin",s.origin().asLong());t.putInt("Rotation",s.turns());
            t.putInt("Flags",after);tag.put(KEY,t);
        });
        return true;
    }
    public static LostPropertyObservation.Site completed(ItemStack stack){
        var t=entry(stack);
        return valid(t)&&t.getInt("Flags")==7
                ?new LostPropertyObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation")):null;
    }
    public static boolean mayWitness(ItemStack stack,LostPropertyObservation.Site s){
        return flags(stack,s)==7&&!entry(stack).contains("Unclaimed");
    }
    public static boolean witnessed(ItemStack stack,LostPropertyObservation.Site s){
        var t=entry(stack);
        return flags(stack,s)==7&&t.contains("Unclaimed",Tag.TAG_BYTE)&&t.getByte("Unclaimed")==1;
    }
    public static boolean recordWitness(ItemStack stack,LostPropertyObservation.Site s){
        if(!mayWitness(stack,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var t=tag.getCompound(KEY);t.putBoolean("Unclaimed",true);tag.put(KEY,t);
        });
        return true;
    }
    public static void summary(ServerPlayer p,ItemStack stack){
        var t=entry(stack);if(!valid(t))return;
        if(t.getInt("Flags")==7)p.displayClientMessage(Component.translatable("story.whileaway.lost.compare"),false);
        else p.displayClientMessage(Component.translatable("story.whileaway.lost.incomplete",Integer.bitCount(t.getInt("Flags"))),false);
        var s=completed(stack);
        if(s!=null&&witnessed(stack,s))p.displayClientMessage(Component.translatable("story.whileaway.lost.unclaimed_record"),false);
        else if(s!=null&&mayWitness(stack,s))p.displayClientMessage(Component.translatable("story.whileaway.lost.unclaimed_hint"),false);
    }
    public static boolean read(ServerPlayer p,ItemStack stack,BlockPos pos){
        if(!p.isAlive()||p.isSpectator())return false;
        var s=LostPropertyObservation.locate(p.serverLevel(),pos);if(s==null)return false;
        int fact=LostPropertyObservation.fact(s,pos);if(fact==0)return false;
        int before=flags(stack,s);
        if(fact==4&&before==7){
            if(witnessed(stack,s))summary(p,stack);
            else if(!io.github.whileaway.UnclaimedEvents.offer(p,stack,s))
                p.displayClientMessage(Component.translatable("story.whileaway.lost.unclaimed_unavailable"),false);
            return true;
        }
        boolean changed=record(stack,s,fact);
        if(!changed)p.displayClientMessage(Component.translatable("story.whileaway.lost.repeat"),false);
        else if(fact==1)p.displayClientMessage(Component.translatable("story.whileaway.lost.intake"),false);
        else if(fact==2)p.displayClientMessage(Component.translatable("story.whileaway.lost.release"),false);
        else p.displayClientMessage(Component.translatable("story.whileaway.lost.hold"),false);
        if(changed&&before!=7&&flags(stack,s)==7)summary(p,stack);
        return true;
    }
}
