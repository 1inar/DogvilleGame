package dogville.server;

import dogville.common.Msg;
import dogville.common.MsgType;
import dogville.common.Pose;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameServerTest {
    private static final class Raw implements AutoCloseable {
        final Socket socket;
        final BufferedReader in;
        final BufferedWriter out;

        Raw(int port) throws IOException {
            socket = new Socket("127.0.0.1", port);
            socket.setSoTimeout(4000);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        void send(String line) throws IOException {
            out.write(line);
            out.write('\n');
            out.flush();
        }

        void send(Msg m) throws IOException { send(m.encode()); }

        Msg next(MsgType type) throws Exception {
            while (true) {
                String line = in.readLine();
                if (line == null) return null;
                Msg m = Msg.decode(line);
                if (m.type == type) return m;
            }
        }

        @Override public void close() throws IOException { socket.close(); }
    }

    private interface Scenario {
        void run(int port) throws Exception;
    }

    private static void withServer(int minPlayers, Scenario s) throws Exception {
        GameEngine engine = new GameEngine(minPlayers, 60_000, 60_000, 60_000, 5, false);
        GameServer server = new GameServer(0, engine);
        server.start();
        try {
            s.run(server.port());
        } finally {
            server.stop();
            engine.stop();
        }
    }

    @Test
    void pingIsAnsweredWithPong() throws Exception {
        withServer(3, port -> {
            try (Raw c = new Raw(port)) {
                c.send(Msg.of(MsgType.PING));
                assertNotNull(c.next(MsgType.PONG));
            }
        });
    }

    @Test
    void garbageGetsBadFormatError() throws Exception {
        withServer(3, port -> {
            try (Raw c = new Raw(port)) {
                c.send("ЭТО|не=протокол|и вообще");
                assertEquals("BAD_FORMAT", c.next(MsgType.ERR).get("code"));
            }
        });
    }

    @Test
    void clientCannotSendServerOnlyMessages() throws Exception {
        withServer(3, port -> {
            try (Raw c = new Raw(port)) {
                c.send(Msg.of(MsgType.START));
                assertEquals("FORBIDDEN", c.next(MsgType.ERR).get("code"));
            }
        });
    }

    @Test
    void actingBeforeJoiningIsRefused() throws Exception {
        withServer(3, port -> {
            try (Raw c = new Raw(port)) {
                c.send(Msg.of(MsgType.MOVE, "dx", 1, "dy", 0));
                assertEquals("NOT_JOINED", c.next(MsgType.ERR).get("code"));
            }
        });
    }

    @Test
    void sameRoleCannotBeTakenTwice() throws Exception {
        withServer(3, port -> {
            try (Raw a = new Raw(port); Raw b = new Raw(port)) {
                a.send(Msg.of(MsgType.JOIN, "name", "Анна", "role", "GRACE"));
                assertEquals("GRACE", a.next(MsgType.JOIN_OK).get("role"));
                b.send(Msg.of(MsgType.JOIN, "name", "Борис", "role", "GRACE"));
                assertNotNull(b.next(MsgType.JOIN_ERR));
            }
        });
    }

    @Test
    void unknownRoleIsRefused() throws Exception {
        withServer(3, port -> {
            try (Raw c = new Raw(port)) {
                c.send(Msg.of(MsgType.JOIN, "name", "Икс", "role", "KING"));
                assertNotNull(c.next(MsgType.JOIN_ERR));
            }
        });
    }

    @Test
    void lobbyShowsPlayersAndReadiness() throws Exception {
        withServer(3, port -> {
            try (Raw a = new Raw(port)) {
                a.send(Msg.of(MsgType.JOIN, "name", "Анна", "role", "TOM"));
                a.next(MsgType.JOIN_OK);
                Msg lobby = a.next(MsgType.LOBBY);
                assertEquals("Анна", lobby.get("TOM"));
                assertEquals("0", lobby.get("TOM_R"));
                assertEquals("", lobby.get("GRACE"));
                a.send(Msg.of(MsgType.READY, "on", 1));
                assertEquals("1", a.next(MsgType.LOBBY).get("TOM_R"));
            }
        });
    }

    @Test
    void gameDoesNotStartUntilEveryoneIsReady() throws Exception {
        withServer(2, port -> {
            try (Raw a = new Raw(port); Raw b = new Raw(port)) {
                a.send(Msg.of(MsgType.JOIN, "name", "А", "role", "GRACE"));
                a.next(MsgType.JOIN_OK);
                b.send(Msg.of(MsgType.JOIN, "name", "Б", "role", "TOM"));
                b.next(MsgType.JOIN_OK);
                a.send(Msg.of(MsgType.READY, "on", 1));
                a.socket.setSoTimeout(600);
                boolean started = true;
                try {
                    a.next(MsgType.START);
                } catch (java.net.SocketTimeoutException e) {
                    started = false;
                }
                assertTrue(!started);
                a.socket.setSoTimeout(4000);
                b.send(Msg.of(MsgType.READY, "on", 1));
                assertNotNull(a.next(MsgType.START));
                assertNotNull(b.next(MsgType.START));
            }
        });
    }

    @Test
    void lateJoinersAreRejectedWhileGameIsRunning() throws Exception {
        withServer(1, port -> {
            try (Raw a = new Raw(port); Raw late = new Raw(port)) {
                a.send(Msg.of(MsgType.JOIN, "name", "А", "role", "GRACE"));
                a.next(MsgType.JOIN_OK);
                a.send(Msg.of(MsgType.READY, "on", 1));
                a.next(MsgType.START);
                late.send(Msg.of(MsgType.JOIN, "name", "Опоздавший", "role", "TOM"));
                assertNotNull(late.next(MsgType.JOIN_ERR));
            }
        });
    }

    @Test
    void movingChangesPositionOnTheServer() throws Exception {
        withServer(1, port -> {
            try (Raw a = new Raw(port)) {
                a.send(Msg.of(MsgType.JOIN, "name", "А", "role", "GRACE"));
                a.next(MsgType.JOIN_OK);
                a.send(Msg.of(MsgType.READY, "on", 1));
                a.next(MsgType.START);
                Pose first = Pose.parse(a.next(MsgType.POS).get("p"));
                a.send(Msg.of(MsgType.MOVE, "dx", 1, "dy", 0));
                Pose moved = first;
                for (int i = 0; i < 40 && moved.x - first.x < 10; i++) moved = Pose.parse(a.next(MsgType.POS).get("p"));
                assertTrue(moved.x - first.x >= 10, "персонаж должен сдвинуться вправо");
                assertEquals(Pose.Facing.RIGHT, moved.facing);
            }
        });
    }

    @Test
    void speedHacksAreIgnoredBecauseClientsOnlySendDirections() throws Exception {
        withServer(1, port -> {
            try (Raw a = new Raw(port)) {
                a.send(Msg.of(MsgType.JOIN, "name", "А", "role", "GRACE"));
                a.next(MsgType.JOIN_OK);
                a.send(Msg.of(MsgType.READY, "on", 1));
                a.next(MsgType.START);
                Pose first = Pose.parse(a.next(MsgType.POS).get("p"));
                a.send(Msg.of(MsgType.MOVE, "dx", 1000, "dy", 0));
                Thread.sleep(400);
                a.send(Msg.of(MsgType.MOVE, "dx", 0, "dy", 0));
                Pose last = first;
                a.socket.setSoTimeout(600);
                try {
                    while (true) last = Pose.parse(a.next(MsgType.POS).get("p"));
                } catch (java.net.SocketTimeoutException e) {
                }
                assertTrue(last.x - first.x < 64 * 0.6, "за 0.4 с нельзя пройти больше положенного");
            }
        });
    }
}