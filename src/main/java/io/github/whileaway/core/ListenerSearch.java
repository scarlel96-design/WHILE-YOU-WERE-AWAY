package io.github.whileaway.core;

/** Bounded last-observed point. Never refresh it from an unseen target. */
public final class ListenerSearch {
    public static final int MEMORY_TICKS=30, REPATH_TICKS=5;
    public record Point(int x,int y,int z){}
    public record Memory(Point point,int seenAt){}
    private ListenerSearch(){}
    public static Memory observe(Memory previous,int age,boolean visible,boolean quiet,int x,int y,int z){
        if(age<0||age>=ListenerLogic.LIFE||quiet)return null;
        if(visible)return new Memory(new Point(x,y,z),age);
        if(previous==null||previous.point()==null||previous.seenAt()<0
                ||age<previous.seenAt()||age-previous.seenAt()>=MEMORY_TICKS)return null;
        return previous;
    }
    public static Point goal(Memory memory,int age,boolean tracking,boolean quiet){
        if(!tracking||quiet||memory==null||age<0||age>=ListenerLogic.LIFE
                ||memory.seenAt()<0||age<memory.seenAt()||age-memory.seenAt()>=MEMORY_TICKS)return null;
        return memory.point();
    }
    public static boolean mayRepath(long age,long last){
        return age>=0&&age<ListenerLogic.LIFE&&(last==-1||(last>=0&&age>=last&&age-last>=REPATH_TICKS));
    }
}
