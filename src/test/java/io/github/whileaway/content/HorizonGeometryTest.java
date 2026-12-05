package io.github.whileaway.content;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class HorizonGeometryTest {
    @Test void all455ColumnsAreCheckedAndUnloadedColumnsNeverQueryHeight(){
        var origin=new BlockPos(10,80,-20);
        for(int t=0;t<4;t++){
            var seen=new HashSet<BlockPos>();
            assertTrue(HorizonGeometry.clearColumns(origin,t,p->true,p->{
                assertTrue(seen.add(p));return p.getY()-3;
            }));
            assertEquals(455,seen.size());
            var rejected=HorizonGeometry.at(origin,t,32,22,51);
            assertTrue(seen.contains(rejected));
            var count=new AtomicInteger();
            assertFalse(HorizonGeometry.clearColumns(origin,t,p->!p.equals(rejected),p->{
                assertNotEquals(rejected,p);count.incrementAndGet();return p.getY()-3;
            }));
            assertEquals(454,count.get());
            assertFalse(HorizonGeometry.clearColumns(origin,t,p->true,
                    p->p.equals(rejected)?p.getY()-2:p.getY()-3));
        }
    }
}
