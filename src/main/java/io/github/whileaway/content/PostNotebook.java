package io.github.whileaway.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Same-site postal records; no inventory grants or canonical story progression. */
public final class PostNotebook {
    private static final String KEY="whileawayPostalOffice";
    private PostNotebook(){}
    private static CompoundTag entry(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    private static boolean valid(CompoundTag t){
        return t.contains("Origin",Tag.TAG_LONG)&&t.contains("Rotation",Tag.TAG_INT)
                &&t.contains("Flags",Tag.TAG_INT)&&t.getInt("Rotation")>=0&&t.getInt("Rotation")<4
                &&t.getInt("Flags")>=1&&t.getInt("Flags")<=3;
    }
    public static int flags(ItemStack stack,PostObservation.Site s){
        var t=entry(stack);
        return s!=null&&valid(t)&&t.getLong("Origin")==s.origin().asLong()
                &&t.getInt("Rotation")==s.turns()?t.getInt("Flags"):0;
    }
    public static boolean record(ItemStack stack,PostObservation.Site s,int fact){
        if(s==null||s.turns()<0||s.turns()>3||(fact!=1&&fact!=2))return false;
        int before=flags(stack,s),after=before|fact;
        if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            tag.remove("whileawayLedgerAudit");
            var t=new CompoundTag();t.putLong("Origin",s.origin().asLong());
            t.putInt("Rotation",s.turns());t.putInt("Flags",after);tag.put(KEY,t);
        });
        return true;
    }
    public static PostObservation.Site completed(ItemStack stack){
        var t=entry(stack);
        return valid(t)&&t.getInt("Flags")==3
                ?new PostObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation")):null;
    }
    public static boolean mayEcho(ItemStack stack,PostObservation.Site s){
        return flags(stack,s)==3&&!entry(stack).contains("Echo");
    }
    public static boolean echoed(ItemStack stack,PostObservation.Site s){
        var t=entry(stack);
        return flags(stack,s)==3&&t.contains("Echo",Tag.TAG_BYTE)&&t.getByte("Echo")==1;
    }
    public static boolean recordEcho(ItemStack stack,PostObservation.Site s){
        if(!mayEcho(stack,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var t=tag.getCompound(KEY);t.putBoolean("Echo",true);tag.put(KEY,t);
        });
        return true;
    }
    public static void summary(ServerPlayer p,ItemStack stack){
        var t=entry(stack);if(!valid(t))return;
        p.displayClientMessage(Component.translatable(t.getInt("Flags")==3?
                "story.whileaway.post.compare":"story.whileaway.post.incomplete"),false);
        var s=completed(stack);
        if(s!=null&&echoed(stack,s))p.displayClientMessage(Component.translatable("story.whileaway.post.echo_record"),false);
        else if(s!=null&&mayEcho(stack,s))p.displayClientMessage(Component.translatable("story.whileaway.post.echo_hint"),false);
    }
    public static boolean read(ServerPlayer p,ItemStack stack,BlockPos pos){
        if(!p.isAlive()||p.isSpectator())return false;
        var s=PostObservation.locate(p.serverLevel(),pos);
        if(s==null)return false;
        int fact=PostObservation.fact(s,pos);
        if(fact==0)return false;
        int before=flags(stack,s);
        if(fact==2&&before==3){
            if(echoed(stack,s))summary(p,stack);
            else if(!io.github.whileaway.PostEchoEvents.offer(p,stack,s))
                p.displayClientMessage(Component.translatable("story.whileaway.post.echo_unavailable"),false);
            return true;
        }
        boolean changed=record(stack,s,fact);
        p.displayClientMessage(Component.translatable(!changed?"story.whileaway.post.repeat":
                fact==1?"story.whileaway.post.accepted":"story.whileaway.post.receipts"),false);
        if(changed&&before!=3&&flags(stack,s)==3){
            p.displayClientMessage(Component.translatable("story.whileaway.post.compare"),false);
            p.displayClientMessage(Component.translatable("story.whileaway.post.echo_hint"),false);
        }
        return true;
    }
}
