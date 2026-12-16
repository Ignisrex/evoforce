package com.silverignis.render;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static com.silverignis.render.MsaaMode.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MsaaModeTest {
    @Test
    void cycleWrapsAndSkipsUnsupportedModes() {
        var supported = EnumSet.allOf(MsaaMode.class);
        assertEquals(X4, OFF.next(supported));
        assertEquals(X8, X4.next(supported));
        assertEquals(OFF, X8.next(supported));
        supported.remove(X8);
        assertEquals(OFF, X4.next(supported));
        assertEquals(X4, X8.bestAvailable(supported));
        supported.clear();
        assertEquals(OFF, OFF.next(supported));
        assertEquals(OFF, X8.bestAvailable(supported));
    }

    @Test
    void supportsLegacyFlagsAndExplicitSampleCounts() {
        assertEquals(X4, parse(null));
        assertEquals(X4, parse("true"));
        assertEquals(OFF, parse("false"));
        assertEquals(OFF, parse("off"));
        assertEquals(X4, parse("4"));
        assertEquals(X8, parse("8x"));
        assertEquals(X8, parse("8"));
    }
}
