package io.github.whileaway.content;

import io.github.whileaway.StoryEvents;
import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Independent item-local weather records, not evidence of a canonical cause. */
public final class WeatherNotebook {
    private static final String KEY="whileawayWeatherStation";
    private WeatherNotebook(){}
    private static CompoundTag entry(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    private static boolean valid(CompoundTag t){
        return t.contains("Origin",Tag.TAG_LONG)&&t.contains("Rotation",Tag.TAG_INT)
                &&t.contains("Flags",Tag.TAG_INT)&&t.getInt("Rotation")>=0&&t.getInt("Rotation")<4
                &&t.getInt("Flags")>=1&&t.getInt("Flags")<=3;
    }
    public static int flags(ItemStack stack,WeatherObservation.Site s){
        var t=entry(stack);
        return s!=null&&valid(t)&&t.getLong("Origin")==s.origin().asLong()
                &&t.getInt("Rotation")==s.turns()?t.getInt("Flags"):0;
    }
    public static boolean record(ItemStack stack,WeatherObservation.Site s,int fact){
        if(s==null||s.turns()<0||s.turns()>3||(fact!=1&&fact!=2))return false;
        int before=flags(stack,s),after=before|fact;
        if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            tag.remove("whileawayShadowComparison");
            var t=new CompoundTag();t.putLong("Origin",s.origin().asLong());
            t.putInt("Rotation",s.turns());t.putInt("Flags",after);tag.put(KEY,t);
        });
        return true;
    }
    public record Reading(int initial,int last){}
    public record Completed(WeatherObservation.Site site,Reading reading){}
    public static Completed completed(ItemStack stack){
        var t=entry(stack);
        if(!valid(t)||t.getInt("Flags")!=3)return null;
        var site=new WeatherObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        var value=reading(stack,site);
        return value==null?null:new Completed(site,value);
    }
    public static boolean mayObserve(ItemStack stack,WeatherObservation.Site s){
        var t=entry(stack);
        return flags(stack,s)==3&&!t.contains("AnomalyInitial")&&!t.contains("AnomalyFinal");
    }
    public static Reading reading(ItemStack stack,WeatherObservation.Site s){
        var t=entry(stack);
        if(flags(stack,s)!=3||!t.contains("AnomalyInitial",Tag.TAG_INT)||!t.contains("AnomalyFinal",Tag.TAG_INT))return null;
        int a=t.getInt("AnomalyInitial"),b=t.getInt("AnomalyFinal");
        return a>=0&&a<=15&&b>=0&&b<=15?new Reading(a,b):null;
    }
    public static boolean recordAnomaly(ItemStack stack,WeatherObservation.Site s,int first,int last){
        if(!mayObserve(stack,s)||first<0||first>15||last<0||last>15)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            var t=tag.getCompound(KEY);t.putInt("AnomalyInitial",first);t.putInt("AnomalyFinal",last);tag.put(KEY,t);
        });
        return true;
    }
    public static void summary(ServerPlayer p,ItemStack stack){
        var t=entry(stack);if(!valid(t))return;
        p.displayClientMessage(Component.translatable(t.getInt("Flags")==3?
                "story.whileaway.weather.compare":"story.whileaway.weather.incomplete"),false);
        if(t.getInt("Flags")==3){
            var s=new WeatherObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
            var result=reading(stack,s);
            if(result!=null)p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_record",result.initial(),result.last()),false);
            else if(mayObserve(stack,s))p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_hint"),false);
        }
    }
    public static boolean read(ServerPlayer p,ItemStack stack,BlockPos pos){
        if(!p.isAlive()||p.isSpectator())return false;
        var s=WeatherObservation.locate(p.serverLevel(),pos);
        if(s==null)return false;
        if(ViewpointTrace.read(p,stack,s,pos))return true;
        if(s.detector().equals(pos)){
            if(flags(stack,s)!=3)p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_hint"),false);
            else if(reading(stack,s)!=null)summary(p,stack);
            else if(!io.github.whileaway.WeatherAnomalyEvents.offer(p,stack,s))
                p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_unavailable"),false);
            return true;
        }
        int fact=WeatherObservation.fact(s,pos);
        if(fact==0)return false;
        int before=flags(stack,s);
        boolean changed=record(stack,s,fact);
        p.displayClientMessage(Component.translatable(!changed?"story.whileaway.weather.repeat":
                fact==1?"story.whileaway.weather.clear":"story.whileaway.weather.absent"),false);
        if(changed&&before!=3&&flags(stack,s)==3){
            p.displayClientMessage(Component.translatable("story.whileaway.weather.compare"),false);
            p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_hint"),false);
            StoryEvents.sound(p,WhileAway.DISPATCH_ABSENT.get(),SoundSource.AMBIENT,pos,.32f);
        }
        return true;
    }
}
