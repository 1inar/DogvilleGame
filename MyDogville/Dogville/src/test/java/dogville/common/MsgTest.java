package dogville.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MsgTest {
    @Test
    void specialCharactersSurviveEncoding() throws Exception {
        Msg a = Msg.of(MsgType.CHAT, "role", "TOM", "text", "a|b=c\\d\nконец\r");
        Msg b = Msg.decode(a.encode());
        assertEquals(MsgType.CHAT, b.type);
        assertEquals("a|b=c\\d\nконец\r", b.get("text"));
        assertFalse(a.encode().contains("\n"));
    }

    @Test
    void messageWithoutFields() throws Exception {
        Msg m = Msg.decode("PING");
        assertEquals(MsgType.PING, m.type);
        assertTrue(m.fields().isEmpty());
    }

    @Test
    void numericFieldAndDefault() throws Exception {
        Msg m = Msg.decode(Msg.of(MsgType.STATE, "cruelty", 45).encode());
        assertEquals(45, m.getInt("cruelty", -1));
        assertEquals(-7, m.getInt("dignity", -7));
    }

    @Test
    void everyTypeRoundTrips() throws Exception {
        for (MsgType t : MsgType.values()) assertEquals(t, Msg.decode(new Msg(t).encode()).type);
    }

    @Test
    void protocolHasTwentyFiveTypes() {
        assertEquals(25, MsgType.values().length);
    }

    @Test
    void malformedLinesAreRejected() {
        String[] bad = {"", "NOPE|a=b", "CHAT|text", "CHAT|=x", "CHAT|a=\\q", "CHAT|a=\\"};
        for (String s : bad) assertThrows(Msg.ProtocolException.class, () -> Msg.decode(s), s);
    }

    @Test
    void tooLongLineIsRejected() {
        StringBuilder big = new StringBuilder("CHAT|text=");
        for (int i = 0; i < Msg.MAX_LINE; i++) big.append('x');
        assertThrows(Msg.ProtocolException.class, () -> Msg.decode(big.toString()));
    }

    @Test
    void directionsAreEnforced() {
        assertFalse(MsgType.START.allowedFromClient());
        assertFalse(MsgType.POS.allowedFromClient());
        assertTrue(MsgType.ACTION.allowedFromClient());
        assertTrue(MsgType.MOVE.allowedFromClient());
        assertTrue(MsgType.CHAT.allowedFromClient());
    }
}