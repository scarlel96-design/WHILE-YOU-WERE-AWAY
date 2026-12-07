package io.github.whileaway.core;

/** A single optional annex record on the survey notebook. */
public final class AnnexLogic {
    public static final int OCCUPIED=1, EMPTY=2, MATCHED=4, MASK=7;
    private AnnexLogic(){}
    public static int read(int flags,int sign){
        return (flags&MASK) | (sign==OCCUPIED||sign==EMPTY?sign:0);
    }
    public static int compare(int flags,boolean firstLit,boolean secondLit){
        flags &= MASK;
        return (flags&(OCCUPIED|EMPTY))==(OCCUPIED|EMPTY) && firstLit==secondLit
                ? flags|MATCHED : flags;
    }
    public static boolean completed(int flags){return (flags&MASK)==MASK;}
}
