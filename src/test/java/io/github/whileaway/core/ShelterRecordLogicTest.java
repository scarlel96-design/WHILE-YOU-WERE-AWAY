package io.github.whileaway.core;

import static io.github.whileaway.core.ShelterRecordLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ShelterRecordLogicTest {
    @Test void comparisonRequiresBothShelterFactsAndBothAnnexRecords(){
        for(int flags=0;flags<4;flags++){
            assertFalse(compared(flags,false));
            assertEquals(flags==3,compared(flags,true));
        }
        assertEquals(0,record(0,4));
        assertEquals(PENDING,record(PENDING,PENDING));
        assertEquals(3,record(record(0,UNVERIFIED),PENDING));
        assertEquals(0,record(4,0));
    }
}
