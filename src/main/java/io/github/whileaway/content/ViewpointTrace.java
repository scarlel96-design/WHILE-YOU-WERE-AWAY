package io.github.whileaway.content;

import io.github.whileaway.WhileAway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/** An authored claimed viewpoint checked against the current physical roof. */
public final class ViewpointTrace {
    private static final String KEY="whileawayWeatherStation", FIELD="Viewpoint";
    private ViewpointTrace(){}
    public static BlockPos eyeSign(WeatherObservation.Site s){return s.at(1,2,7);}
    public static BlockPos targetSign(WeatherObservation.Site s){return s.at(11,2,5);}
    public static BlockPos ceiling(WeatherObservation.Site s){return s.at(6,5,6);}
    public static BlockPos eye(WeatherObservation.Site s){return s.at(6,6,6);}
    public static BlockPos target(WeatherObservation.Site s){return s.at(6,2,6);}
    private static boolean loaded(ServerLevel l,BlockPos p){
        return !l.isOutsideBuildHeight(p)&&l.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;
    }
    private static boolean sign(ServerLevel l,BlockPos p,String... lines){
        if(!loaded(l,p)||!(l.getBlockEntity(p) instanceof SignBlockEntity s))return false;
        for(int i=0;i<4;i++)if(!lines[i].equals(s.getFrontText().getMessage(i,false).getString()))return false;
        return true;
    }
    public static boolean plates(ServerLevel l,WeatherObservation.Site s){
        return s!=null&&s.turns()>=0&&s.turns()<4
                &&sign(l,eyeSign(s),"V-07","EYE 6 6 6","VIEW DOWN","시점")
                &&sign(l,targetSign(s),"V-07","TARGET 6 2 6","FRAME 01","대상");
    }
    public static boolean obstructed(ServerLevel l,WeatherObservation.Site s){
        if(!plates(l,s)||!WeatherObservation.intact(l,s))return false;
        var e=eye(s);var c=ceiling(s);
        if(!loaded(l,e)||!loaded(l,c)||!loaded(l,target(s)))return false;
        return l.getBlockState(e).is(Blocks.WEATHERED_CUT_COPPER)
                &&l.getBlockState(e).isCollisionShapeFullBlock(l,e)
                &&l.getBlockState(c).is(Blocks.DARK_OAK_PLANKS)
                &&l.getBlockState(c).isCollisionShapeFullBlock(l,c)
                &&l.getBlockState(target(s)).isAir();
    }
    public static int flags(ItemStack book,WeatherObservation.Site s){
        if(!book.is(WhileAway.RAIL_SURVEY_KIT.get())||WeatherNotebook.flags(book,s)!=3)return 0;
        var t=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        int n=t.getInt(FIELD);
        return t.contains(FIELD,Tag.TAG_INT)&&n>=1&&n<=7&&(n<4||n==7)?n:0;
    }
    public static boolean record(ItemStack book,WeatherObservation.Site s,int fact){
        if(!book.is(WhileAway.RAIL_SURVEY_KIT.get())||WeatherNotebook.flags(book,s)!=3||(fact!=1&&fact!=2))return false;
        int before=flags(book,s),after=before|fact;
        if(before==after)return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            var t=tag.getCompound(KEY);t.putInt(FIELD,after);tag.put(KEY,t);
        });return true;
    }
    public static boolean compare(ServerLevel l,ItemStack book,WeatherObservation.Site s){
        if(flags(book,s)!=3||!obstructed(l,s))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,book,tag->{
            tag.remove("whileawayShadowComparison");
            var t=tag.getCompound(KEY);t.putInt(FIELD,7);tag.put(KEY,t);
        });return true;
    }
    public static WeatherObservation.Site completedSite(ItemStack book){
        var t=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        if(!t.contains("Origin",Tag.TAG_LONG)||!t.contains("Rotation",Tag.TAG_INT))return null;
        var s=new WeatherObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        return flags(book,s)==7?s:null;
    }
    public static void summary(ServerPlayer p,ItemStack book){
        var t=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
        if(!t.contains("Origin",Tag.TAG_LONG)||!t.contains("Rotation",Tag.TAG_INT))return;
        var s=new WeatherObservation.Site(BlockPos.of(t.getLong("Origin")),t.getInt("Rotation"));
        int n=flags(book,s);
        if(n==7)p.displayClientMessage(Component.translatable("story.whileaway.viewpoint.record"),false);
        else if(n==3)p.displayClientMessage(Component.translatable("story.whileaway.viewpoint.hint"),false);
    }
    public static boolean read(ServerPlayer p,ItemStack book,WeatherObservation.Site s,BlockPos clicked){
        if(!p.isAlive()||p.isSpectator()||!plates(p.serverLevel(),s))return false;
        int fact=clicked.equals(eyeSign(s))?1:clicked.equals(targetSign(s))?2:0;
        if(fact==0&&!clicked.equals(ceiling(s)))return false;
        if(WeatherNotebook.flags(book,s)!=3){
            p.displayClientMessage(Component.translatable("story.whileaway.viewpoint.source"),false);return true;
        }
        if(fact!=0){
            record(book,s,fact);
            p.displayClientMessage(Component.translatable(fact==1?"story.whileaway.viewpoint.eye":"story.whileaway.viewpoint.target"),false);
            summary(p,book);return true;
        }
        if(flags(book,s)==7){summary(p,book);return true;}
        if(compare(p.serverLevel(),book,s))summary(p,book);
        else p.displayClientMessage(Component.translatable(flags(book,s)==3?
                "story.whileaway.viewpoint.changed":"story.whileaway.viewpoint.plates"),false);
        return true;
    }
}
