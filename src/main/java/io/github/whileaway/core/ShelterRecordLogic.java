package io.github.whileaway.core;

/** Optional notebook-local facts. The correlation does not establish causation. */
public final class ShelterRecordLogic {
    public static final int PENDING=1, UNVERIFIED=2, MASK=3;
    private ShelterRecordLogic(){}
    public static int record(int flags,int fact){
        return (flags&MASK)|(fact==PENDING||fact==UNVERIFIED?fact:0);
    }
    public static boolean compared(int flags,boolean annexRead){
        return (flags&MASK)==MASK&&annexRead;
    }
}
