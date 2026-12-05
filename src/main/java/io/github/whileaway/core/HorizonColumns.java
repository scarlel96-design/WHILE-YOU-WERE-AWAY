package io.github.whileaway.core;

import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Pure coordinate and loaded-column contract, without game classes. */
public final class HorizonColumns {
    public static final int BASE_Y=22, TOP_Y=49, HALF_DEPTH=3;
    public record Column(int x,int y,int z){}
    private HorizonColumns(){}
    public static Column at(Column origin,int turns,int across,int up,int forward){
        int dx,dz;
        switch(turns){
            case 0 -> {dx=across;dz=forward;}
            case 1 -> {dx=-forward;dz=across;}
            case 2 -> {dx=-across;dz=-forward;}
            case 3 -> {dx=forward;dz=-across;}
            default -> throw new IllegalArgumentException("Invalid rotation");
        }
        return new Column(origin.x()+dx,origin.y()+up,origin.z()+dz);
    }
    public static boolean clear(Column origin,int turns,Predicate<Column> loaded,ToIntFunction<Column> height){
        if(turns<0||turns>3)return false;
        for(int a=-HorizonEventLogic.HALF_SPAN;a<=HorizonEventLogic.HALF_SPAN;a++)
            for(int d=-HALF_DEPTH;d<=HALF_DEPTH;d++){
                var p=at(origin,turns,a,BASE_Y,HorizonEventLogic.DISTANCE+d);
                if(!loaded.test(p)||height.applyAsInt(p)>=p.y()-2)return false;
            }
        return true;
    }
}
