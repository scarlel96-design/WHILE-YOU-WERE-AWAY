package io.github.whileaway.content;

import io.github.whileaway.DispatchEchoEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** One archive record per notebook. No campaign authority or world mutation. */
public final class DispatchNotebook {
    private static final String KEY="whileawayDispatchArchive";
    private DispatchNotebook(){}
    private static CompoundTag entry(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    private static boolean valid(CompoundTag t){
        return t.contains("Origin",Tag.TAG_LONG)&&t.contains("Rotation",Tag.TAG_INT)
                &&t.contains("Flags",Tag.TAG_INT)&&t.getInt("Rotation")>=0&&t.getInt("Rotation")<4
                &&(t.getInt("Flags")&~7)==0&&((t.getInt("Flags")&4)==0||(t.getInt("Flags")&3)==3);
    }
    public static int flags(ItemStack stack,DispatchObservation.Site s){
        var t=entry(stack);
        return valid(t)&&t.getLong("Origin")==s.origin().asLong()&&t.getInt("Rotation")==s.turns()?t.getInt("Flags"):0;
    }
    private static void store(ItemStack stack,DispatchObservation.Site s,int flags){
        if(s.turns()<0||s.turns()>3)throw new IllegalArgumentException("Invalid rotation");
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            tag.remove("whileawayOpeningFragment");
            var t=new CompoundTag();t.putLong("Origin",s.origin().asLong());
            t.putInt("Rotation",s.turns());t.putInt("Flags",flags);tag.put(KEY,t);
        });
    }
    public static boolean record(ItemStack stack,DispatchObservation.Site s,int fact){
        if(fact!=1&&fact!=2)return false;
        int before=flags(stack,s),after=before|fact;
        if(before==after)return false;
        store(stack,s,after);return true;
    }
    public static boolean compare(ItemStack stack,DispatchObservation.Site s,boolean matching){
        if(!matching||flags(stack,s)!=3)return false;
        store(stack,s,7);return true;
    }
    public static boolean echoCompleted(ItemStack stack,DispatchObservation.Site s){
        var t=entry(stack);
        return flags(stack,s)==7&&t.contains("EchoCompleted",Tag.TAG_BYTE)&&t.getBoolean("EchoCompleted");
    }
    public static boolean completeEcho(ItemStack stack,DispatchObservation.Site s){
        if(flags(stack,s)!=7||echoCompleted(stack,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var t=tag.getCompound(KEY);t.putBoolean("EchoCompleted",true);tag.put(KEY,t);
        });
        return true;
    }
    public static DispatchObservation.Site completedSite(ItemStack stack){
        var t=entry(stack);
        if(!valid(t)||t.getInt("Flags")!=7||!t.contains("EchoCompleted",Tag.TAG_BYTE)
                ||!t.getBoolean("EchoCompleted"))return null;
        return new DispatchObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
    }
    public static boolean collapseRecorded(ItemStack stack,DispatchObservation.Site s){
        if(s==null||!s.equals(completedSite(stack)))return false;
        var t=entry(stack);
        return t.contains("CollapseOrigin",Tag.TAG_LONG)&&t.contains("CollapseTurns",Tag.TAG_INT)
                &&t.getInt("CollapseTurns")>=0&&t.getInt("CollapseTurns")<4;
    }
    public static boolean recordCollapse(ItemStack stack,DispatchObservation.Site s,BlockPos origin,int turns){
        if(s==null||!s.equals(completedSite(stack))||collapseRecorded(stack,s)
                ||origin==null||turns<0||turns>3)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var t=tag.getCompound(KEY);
            t.putLong("CollapseOrigin",origin.asLong());t.putInt("CollapseTurns",turns);tag.put(KEY,t);
        });
        return true;
    }
    public record CollapseTrace(BlockPos origin,int turns,boolean departed,boolean examined){}
    public static CollapseTrace collapseTrace(ItemStack stack){
        var site=completedSite(stack);
        if(!collapseRecorded(stack,site))return null;
        var t=entry(stack);
        if((t.contains("CollapseDeparted")&&!t.contains("CollapseDeparted",Tag.TAG_BYTE))
                ||(t.contains("CollapseExamined")&&!t.contains("CollapseExamined",Tag.TAG_BYTE)))return null;
        boolean departed=t.getBoolean("CollapseDeparted"),examined=t.getBoolean("CollapseExamined");
        if(examined&&!departed)return null;
        return new CollapseTrace(BlockPos.of(t.getLong("CollapseOrigin")),t.getInt("CollapseTurns"),departed,examined);
    }
    public static boolean noteCollapseDeparture(ItemStack stack,BlockPos pos){
        var t=collapseTrace(stack);
        if(t==null||t.departed()||!io.github.whileaway.core.CollapseReturnLogic.departed(t.origin().distSqr(pos)))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var e=tag.getCompound(KEY);e.putBoolean("CollapseDeparted",true);tag.put(KEY,e);
        });
        return true;
    }
    public static boolean examineCollapse(ItemStack stack,CollapseTrace expected){
        var t=collapseTrace(stack);
        if(t==null||!t.equals(expected)||!t.departed()||t.examined())return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var e=tag.getCompound(KEY);e.putBoolean("CollapseExamined",true);tag.put(KEY,e);
        });
        return true;
    }
    public static boolean emptyTrainRecorded(ItemStack stack){
        var trace=collapseTrace(stack);
        var t=entry(stack);
        return trace!=null&&trace.examined()&&t.contains("EmptyTrainObserved",Tag.TAG_BYTE)&&t.getBoolean("EmptyTrainObserved");
    }
    public static boolean recordEmptyTrain(ItemStack stack,DispatchObservation.Site site,CollapseTrace expected){
        var t=entry(stack);
        if(site==null||!site.equals(completedSite(stack))||expected==null||!expected.examined()
                ||!expected.equals(collapseTrace(stack))||t.contains("EmptyTrainObserved"))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var e=tag.getCompound(KEY);e.putBoolean("EmptyTrainObserved",true);tag.put(KEY,e);
        });
        return true;
    }
    public static boolean mayRecordEmptyTrain(ItemStack stack){
        var trace=collapseTrace(stack);
        return trace!=null&&trace.examined()&&!entry(stack).contains("EmptyTrainObserved");
    }
    public static void summary(ServerPlayer p,ItemStack stack){
        var t=entry(stack);
        if(valid(t))p.displayClientMessage(Component.translatable("story.whileaway.dispatch.summary",
                Component.translatable(t.getInt("Flags")==7?"story.whileaway.dispatch.complete":"story.whileaway.dispatch.incomplete")),false);
        var site=completedSite(stack);
        if(site!=null){
            if(collapseRecorded(stack,site)){
                var origin=BlockPos.of(t.getLong("CollapseOrigin"));
                p.displayClientMessage(Component.translatable("story.whileaway.collapse.record_location",origin.getX(),origin.getY(),origin.getZ()),false);
                var trace=collapseTrace(stack);
                if(trace!=null){
                    String key=trace.examined()?"story.whileaway.collapse.return_examined":
                            trace.departed()?"story.whileaway.collapse.return_hint":"story.whileaway.collapse.return_depart_hint";
                    p.displayClientMessage(Component.translatable(key),false);
                    if(trace.examined()){
                        if(emptyTrainRecorded(stack))
                            p.displayClientMessage(Component.translatable("story.whileaway.empty_train.record"),false);
                        else if(mayRecordEmptyTrain(stack))
                            p.displayClientMessage(Component.translatable("story.whileaway.empty_train.hint"),false);
                    }
                }
            }else p.displayClientMessage(Component.translatable("story.whileaway.collapse.hint"),false);
        }
    }
    public static boolean read(ServerPlayer p,ItemStack stack,BlockPos clicked){
        if(!p.isAlive()||p.isSpectator())return false;
        var site=DispatchObservation.locate(p.serverLevel(),clicked);
        if(site==null)return false;
        if(io.github.whileaway.MemoryFragmentEvents.read(p,stack,site,clicked))return true;
        int fact=DispatchObservation.fact(site,clicked);
        if(fact!=0){
            record(stack,site,fact);
            p.displayClientMessage(Component.translatable(fact==1?"story.whileaway.dispatch.departure":"story.whileaway.dispatch.arrival"),false);
            if(flags(stack,site)==3)p.displayClientMessage(Component.translatable("story.whileaway.dispatch.instructions"),false);
            return true;
        }
        int before=flags(stack,site);
        String message;
        if(before==7)message="story.whileaway.dispatch.repeat";
        else if(before!=3)message="story.whileaway.dispatch.first";
        else if(compare(stack,site,DispatchObservation.matches(p.serverLevel(),site)))
            message="story.whileaway.dispatch.match";
        else message="story.whileaway.dispatch.mismatch";
        p.displayClientMessage(Component.translatable(message),false);
        if(flags(stack,site)==7&&!echoCompleted(stack,site))
            DispatchEchoEvents.offer(p,stack,site);
        return true;
    }
}
