package dogville.server;

import dogville.client.NetworkClient;
import dogville.common.Action;
import dogville.common.Msg;
import dogville.common.MsgType;
import dogville.common.Role;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameEngineTest {
    private static String playGame(int rounds, Function<Role, Action> plan, int graceVote) throws Exception {
        GameEngine engine = new GameEngine(3, 50, 150, 300, rounds, true);
        GameServer server = new GameServer(0, engine);
        server.start();
        CompletableFuture<String> ending = new CompletableFuture<>();
        List<NetworkClient> clients = new ArrayList<>();
        try {
            for (Role r : Role.values()) {
                NetworkClient c = NetworkClient.connect("127.0.0.1", server.port());
                clients.add(c);
                c.start(new NetworkClient.Listener() {
                    @Override public void onMessage(Msg m) {
                        switch (m.type) {
                            case JOIN_OK:
                                c.send(Msg.of(MsgType.READY, "on", 1));
                                break;
                            case ROUND:
                                c.send(Msg.of(MsgType.ACTION, "id", plan.apply(r).name()));
                                break;
                            case VOTE_OPEN:
                                c.send(Msg.of(MsgType.VOTE, "id", m.get("id"), "choice", r == Role.GRACE ? graceVote : 1));
                                break;
                            case END:
                                ending.complete(m.get("ending"));
                                break;
                            default:
                                break;
                        }
                    }

                    @Override public void onClosed(String reason) { }
                });
                c.send(Msg.of(MsgType.JOIN, "name", r.title, "role", r.name()));
            }
            return ending.get(60, TimeUnit.SECONDS);
        } finally {
            for (NetworkClient c : clients) c.close();
            server.stop();
            engine.stop();
        }
    }

    @Test
    void quietTownEndsInHarmony() throws Exception {
        assertEquals("HARMONY", playGame(2, Action::passFor, 0));
    }

    @Test
    void abuseBreaksGrace() throws Exception {
        assertEquals("BROKEN", playGame(3, r -> r == Role.TOM ? Action.T_ASK_MORE : Action.passFor(r), 0));
    }

    @Test
    void lettersThenMercy() throws Exception {
        assertEquals("MERCY", playGame(2, r -> r == Role.TOM ? Action.T_LETTER : Action.passFor(r), 0));
    }

    @Test
    void lettersThenJudgment() throws Exception {
        assertEquals("JUDGMENT", playGame(2, r -> r == Role.TOM ? Action.T_LETTER : Action.passFor(r), 1));
    }
}