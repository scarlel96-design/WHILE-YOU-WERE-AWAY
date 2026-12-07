package io.github.whileaway.content;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Derive a comparison from current independent notebook records. No new authority or stored flag. */
public final class FieldComparison {
    public record Result(WeatherObservation.Site weather,DispatchObservation.Site dispatch,
                         WeatherNotebook.Reading reading,int clockGapMinutes,boolean emptyTrain){}
    private FieldComparison(){}
    public static Result inspect(ItemStack book){
        var w=WeatherNotebook.completed(book);
        var d=DispatchNotebook.completedSite(book);
        if(w==null||d==null||w.site().origin().equals(d.origin()))return null;
        // These are clock labels on the exact authored signs, not chronological timestamps.
        int gap=(22*60+40)-(18*60+10);
        return new Result(w.site(),d,w.reading(),gap,DispatchNotebook.emptyTrainRecorded(book));
    }
    private static String location(BlockPos p){return p.getX()+", "+p.getY()+", "+p.getZ();}
    public static void summary(ServerPlayer player,ItemStack book){
        var result=inspect(book);if(result==null)return;
        player.displayClientMessage(Component.translatable("story.whileaway.field_comparison.compare",
                location(result.weather().origin()),location(result.dispatch().origin()),result.clockGapMinutes()),false);
        player.displayClientMessage(Component.translatable("story.whileaway.field_comparison.power",
                result.reading().initial(),result.reading().last()),false);
        if(result.emptyTrain())player.displayClientMessage(Component.translatable("story.whileaway.field_comparison.train"),false);
    }
}
