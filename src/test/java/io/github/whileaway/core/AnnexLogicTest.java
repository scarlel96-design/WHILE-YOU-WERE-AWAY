package io.github.whileaway.core;

import static io.github.whileaway.core.AnnexLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AnnexLogicTest {
    @Test void bothRecordsAndEqualLampsAreRequired(){
        for(int flags=0;flags<8;flags++){
            for(boolean a:new boolean[]{false,true})for(boolean b:new boolean[]{false,true}){
                int expected=(flags&3)==3 && a==b ? flags|MATCHED:flags;
                assertEquals(expected,compare(flags,a,b));
            }
        }
        assertEquals(0,read(0,MATCHED));
        assertEquals(OCCUPIED,read(OCCUPIED,OCCUPIED));
        assertEquals(3,read(read(0,OCCUPIED),EMPTY));
        assertEquals(3,compare(3,true,false));
        assertTrue(completed(compare(3,true,true)));
        assertTrue(completed(compare(3,false,false)));
        assertFalse(completed(compare(OCCUPIED,false,false)));
    }
}
