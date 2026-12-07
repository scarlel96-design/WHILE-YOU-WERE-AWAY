package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Compare two independent viewpoint records without asserting a common historical cause. */
public final class ShadowComparison {
    private static final String KEY="whileawayShadowComparison";
    public static final int ANNEX=1, WEATHER=2;
    public record Pair(AnnexObservation.Site annex,WeatherObservation.Site weather){}
    private ShadowComparison(){}
    public static Pair pair(ItemStack book){
        if(!book.is(WhileAway.RAIL_SURVEY_KIT.get()))return null;
        var annex=ShadowTraceNotebook.completedSite(book);
        var weather=ViewpointTrace.completedSite(book);
        if(annex==null||weather==null||annex.origin().equals(weather.origin()))return null;
        return new Pair(annex,weather);
    }
    private static CompoundTag entry(ItemStack book){
        return book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
    }
    public static int checks(ItemStack book){
        var p=pair(book);if(p==null)return 0;
        var t=entry(book);
        if(!t.contains("Annex",Tag.TAG_LONG)||!t.contains("AnnexTurn",Tag.TAG_INT)
                ||!t.contains("Weather",Tag.TAG_LONG)||!t.contains("WeatherTurn",Tag.TAG_INT)
                ||!t.contains("Checks",Tag.TAG_INT)||t.getLong("Annex")!=p.annex().origin().asLong()
                ||t.getInt("AnnexTurn")!=p.annex().turns()||t.getLong("Weather")!=p.weather().origin().asLong()
                ||t.getInt("WeatherTurn")!=p.weather().turns())return 0;
        int flags=t.getInt("Checks");return flags>=1&&flags<=3?flags:0;
    }
    private static boolean store(ItemStack book,Pair p,int check){
        if(p==null||!p.equals(pair(book))||(check!=ANNEX&&check!=WEATHER))return false;
        int before=checks(book),after=before|check;
        if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var t=new CompoundTag();
            t.putLong("Annex",p.annex().origin().asLong());t.putInt("AnnexTurn",p.annex().turns());
            t.putLong("Weather",p.weather().origin().asLong());t.putInt("WeatherTurn",p.weather().turns());
            t.putInt("Checks",after);tag.put(KEY,t);
        });
        return true;
    }
    public static boolean annexValid(ServerLevel l,AnnexObservation.Site s){
        return l.dimension().equals(Level.OVERWORLD)&&s!=null&&s.turns()>=0&&s.turns()<4
                &&AnnexObservation.intact(l,s)&&ShadowTraceSpace.clear(l,s,p->loaded(l,p))
                &&ShadowTraceSpace.unoccupied(l,s);
    }
    private static boolean loaded(ServerLevel l,BlockPos p){
        return !l.isOutsideBuildHeight(p)&&l.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;
    }
    public static boolean recheckAnnex(ServerLevel l,ItemStack book,AnnexObservation.Site s){
        var p=pair(book);
        return p!=null&&p.annex().equals(s)&&annexValid(l,s)&&store(book,p,ANNEX);
    }
    public static boolean recheckWeather(ServerLevel l,ItemStack book,WeatherObservation.Site s){
        var p=pair(book);
        return p!=null&&p.weather().equals(s)&&l.dimension().equals(Level.OVERWORLD)
                &&ViewpointTrace.obstructed(l,s)&&store(book,p,WEATHER);
    }
    public static void summary(ServerPlayer p,ItemStack book){
        var pair=pair(book);if(pair==null)return;
        int n=checks(book);
        if(n==3){
            p.displayClientMessage(Component.translatable("story.whileaway.shadow_comparison.limit"),false);
            p.displayClientMessage(Component.translatable("story.whileaway.shadow_comparison.question"),false);
            return;
        }
        if((n&ANNEX)==0)p.displayClientMessage(Component.translatable("story.whileaway.shadow_comparison.annex_hint",
                coordinate(pair.annex().origin())),false);
        if((n&WEATHER)==0)p.displayClientMessage(Component.translatable("story.whileaway.shadow_comparison.weather_hint",
                coordinate(pair.weather().origin())),false);
    }
    private static String coordinate(BlockPos p){return p.getX()+", "+p.getY()+", "+p.getZ();}
    public static boolean read(ServerPlayer p,ItemStack book,BlockPos clicked){
        if(!p.isAlive()||p.isSpectator()||!p.isShiftKeyDown()||!p.level().dimension().equals(Level.OVERWORLD))return false;
        var pair=pair(book);if(pair==null)return false;
        var l=p.serverLevel();boolean valid,added;int check;
        if(clicked.equals(pair.annex().empty())){
            check=ANNEX;
            valid=pair.annex().equals(AnnexObservation.locate(l,clicked))&&annexValid(l,pair.annex());
            added=valid&&recheckAnnex(l,book,pair.annex());
        }else if(clicked.equals(ViewpointTrace.ceiling(pair.weather()))){
            check=WEATHER;
            valid=pair.weather().equals(WeatherObservation.locate(l,clicked))&&ViewpointTrace.obstructed(l,pair.weather());
            added=valid&&recheckWeather(l,book,pair.weather());
        }else return false;
        p.displayClientMessage(Component.translatable(!valid?"story.whileaway.shadow_comparison.changed":
                !added?"story.whileaway.shadow_comparison.repeat":
                check==ANNEX?"story.whileaway.shadow_comparison.annex_check":"story.whileaway.shadow_comparison.weather_check"),false);
        if(valid)summary(p,book);
        return true;
    }
}
