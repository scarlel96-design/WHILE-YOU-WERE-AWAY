package io.github.whileaway.core;
import static io.github.whileaway.core.ThicketLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class WoodlandEscapeTest {
    @Test void distinguishThresholds(){
        assertEquals(0,escapeMethod(new State(Phase.LISTEN,0,38,58,80),true,false));
        assertEquals(1,escapeMethod(new State(Phase.LISTEN,0,39,0,80),true,true));
        assertEquals(2,escapeMethod(new State(Phase.LISTEN,0,0,59,80),false,false));
        assertEquals(3,escapeMethod(new State(Phase.LISTEN,0,39,59,80),true,false));
        assertEquals(0,escapeMethod(new State(Phase.LISTEN,0,39,59,80),false,true));
    }
}
