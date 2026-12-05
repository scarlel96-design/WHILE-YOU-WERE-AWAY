package io.github.whileaway.content;

import static org.junit.jupiter.api.Assertions.*;
import io.github.whileaway.core.HorizonColumns;
import io.github.whileaway.core.HorizonColumns.Column;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class HorizonGeometryTest {
    @Test void all455ColumnsAreCheckedAndUnloadedColumnsNeverQueryHeight(){
        var origin=new Column(10,80,-20);
        for(int t=0;t<4;t++){
            var seen=new HashSet<Column>();
            assertTrue(HorizonColumns.clear(origin,t,p->true,p->{
                assertTrue(seen.add(p));return p.y()-3;
            }));
            assertEquals(455,seen.size());
            var rejected=HorizonColumns.at(origin,t,32,22,51);
            assertTrue(seen.contains(rejected));
            var count=new AtomicInteger();
            assertFalse(HorizonColumns.clear(origin,t,p->!p.equals(rejected),p->{
                assertNotEquals(rejected,p);count.incrementAndGet();return p.y()-3;
            }));
            assertEquals(454,count.get());
            assertFalse(HorizonColumns.clear(origin,t,p->true,
                    p->p.equals(rejected)?p.y()-2:p.y()-3));
        }
    }
}
