package io.github.whileaway.core;

/** Bounded mining rhythm and a fourth, unexplained strike. No player history is persisted. */
public final class DeepEchoLogic {
    public static final int MIN_GAP=6, MAX_GAP=30, QUIET=40, EXPIRE=120;
    public static final int VISUAL=60, LIMIT=180, COOLDOWN=6000;
    public record Rhythm(long first,long second,long third,int count){}
    private DeepEchoLogic(){}
    public static Rhythm empty(){return new Rhythm(0,0,0,0);}
    public static Rhythm sample(Rhythm r,long now){
        if(now<0)return empty();
        long last=last(r);
        if(r.count()==0||now<last||now-last<MIN_GAP||now-last>MAX_GAP)
            return new Rhythm(now,0,0,1);
        return switch(r.count()){
            case 1 -> new Rhythm(r.first(),now,0,2);
            case 2 -> new Rhythm(r.first(),r.second(),now,3);
            default -> new Rhythm(r.second(),r.third(),now,3);
        };
    }
    public static long last(Rhythm r){
        return switch(r.count()){case 1 -> r.first();case 2 -> r.second();case 3 -> r.third();default -> -1;};
    }
    public static boolean ready(Rhythm r,long now){
        return r.count()==3&&now>=r.third()&&now-r.third()>=QUIET&&now-r.third()<=EXPIRE;
    }
    public static boolean expired(Rhythm r,long now){
        return r.count()>0&&(now<last(r)||now-last(r)>EXPIRE);
    }
    public static int cueAt(Rhythm r,int index){
        if(r.count()!=3||index<0||index>3)throw new IllegalArgumentException("Invalid rhythm");
        int first=(int)(r.second()-r.first()),second=(int)(r.third()-r.second());
        if(first<MIN_GAP||first>MAX_GAP||second<MIN_GAP||second>MAX_GAP)
            throw new IllegalArgumentException("Invalid interval");
        return switch(index){case 0 -> 0;case 1 -> first;case 2 -> first+second;default -> first+2*second;};
    }
    public static boolean canStart(long now,long last){
        return now>=0&&(last<0||(now>=last&&now-last>=COOLDOWN));
    }
    public static double height(int age,int fragment){
        double u=Math.clamp((age-fragment*4)/40.0,0,1);
        return .12+2.35*u*u*(3-2*u);
    }
}
