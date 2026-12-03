package dogville.server;

import dogville.common.Action;
import dogville.common.Msg;
import dogville.common.MsgType;
import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Game implements ClientHandler.Listener {

    private static final int MAX_CHAPTERS = 5;

    private final GameServer server;
    private final Map<ClientHandler, Role> roles = new LinkedHashMap<>();
    private final Map<Role, Pose> poses = new LinkedHashMap<>();
    private final Map<Role, Action> pending = new LinkedHashMap<>();

    private int chapter = 0;
    private boolean started = false;
    private int cruelty = 0;
    private int dignity = 0;
    private int alarm = 0;
    private int score = 0;

    public Game() {
        this.server = new GameServer(5555, this);
    }

    public void start() throws Exception {
        server.start();
        System.out.println("Dogville server on port " + server.port());
    }

    @Override
    public void onMessage(ClientHandler from, Msg msg) {
        switch (msg.type) {
            case JOIN:
                handleJoin(from, msg);
                break;
            case READY:
                handleReady(from);
                break;
            case ACTION:
                handleAction(from, msg);
                break;
            case CHAT:
                server.broadcast(Msg.of(MsgType.CHAT, "from", roles.get(from), "text", msg.get("text", "")));
                break;
            case LEAVE:
                from.close();
                break;
            default:
                break;
        }
    }

    @Override
    public void onDisconnect(ClientHandler from) {
        Role role = roles.remove(from);
        if (role != null) {
            System.out.println(role + " disconnected");
        }
    }

    private void handleJoin(ClientHandler from, Msg msg) {
        if (started) {
            from.send(Msg.of(MsgType.JOIN_ERR, "text", "игра уже началась"));
            return;
        }
        Role role = Role.parse(msg.get("role", ""));
        if (role == null || roles.containsValue(role)) {
            from.send(Msg.of(MsgType.JOIN_ERR, "text", "роль занята или неизвестна"));
            return;
        }
        roles.put(from, role);
        poses.put(role, Town.spawn(role));
        from.send(Msg.of(MsgType.JOIN_OK, "id", from.id(), "role", role.name()));
        server.broadcast(Msg.of(MsgType.LOBBY, "players", roles.size()));
        System.out.println(role + " joined");
    }

    private void handleReady(ClientHandler from) {
        if (started || !roles.containsKey(from)) {
            return;
        }
        if (roles.size() < 3) {
            from.send(Msg.of(MsgType.ERR, "code", "WAIT", "text", "нужно 3 игрока"));
            return;
        }
        started = true;
        server.broadcast(Msg.of(MsgType.START, "chapters", MAX_CHAPTERS));
        nextChapter();
    }

    private void nextChapter() {
        chapter++;
        pending.clear();
        for (Map.Entry<ClientHandler, Role> e : roles.entrySet()) {
            e.getKey().send(buildRound(e.getValue()));
        }
    }

    private Msg buildRound(Role role) {
        Msg m = Msg.of(MsgType.ROUND, "chapter", chapter,
                "cruelty", cruelty, "dignity", dignity, "alarm", alarm, "score", score);

        List<Action> available = new ArrayList<>();


        for (Action a : Action.forRole(role)) {
            Pose p = poses.get(role);
            Pose grace = poses.get(Role.GRACE);
            if (a.isAvailable(p.x, p.y, grace.x, grace.y)) {
                available.add(a);
            }
        }
        StringBuilder ids = new StringBuilder();
        for (Action a : available) {
            if (ids.length() > 0) {
                ids.append(',');
            }
            ids.append(a.name());
        }
        m.put("actions", ids.toString());

        StringBuilder pos = new StringBuilder();
        for (Map.Entry<Role, Pose> e : poses.entrySet()) {
            if (pos.length() > 0) {
                pos.append(';');
            }
            pos.append(e.getKey().name()).append(':').append(e.getValue().encode());
        }
        m.put("poses", pos.toString());
        return m;
    }

        private void handleAction(ClientHandler from, Msg msg) {
        Role role = roles.get(from);
        if (role == null || !started) {
            return;
        }
        Action action = Action.parse(msg.get("action", ""));
        if (action == null || action.role != role) {
            from.send(Msg.of(MsgType.ERR, "code", "BAD_ACTION", "text", "действие недоступно"));
            return;
        }
        pending.put(role, action);
        from.send(Msg.of(MsgType.ACTION_ACK, "action", action.name()));
        if (pending.size() == roles.size()) {
            resolve();
        }
    }

    private void resolve() {
        StringBuilder log = new StringBuilder();
        for (Map.Entry<Role, Action> e : pending.entrySet()) {
            Action a = e.getValue();
            cruelty += a.dCruelty;
            dignity += a.dDignity;
            alarm += a.dAlarm;
            score += a.dScore;
            if (log.length() > 0) {
                log.append('\n');
            }
            log.append(e.getKey().title).append(' ').append(a.story);
        }
        for (Map.Entry<ClientHandler, Role> e : roles.entrySet()) {
            e.getKey().send(Msg.of(MsgType.RESULT, "text", log.toString(),
                    "cruelty", cruelty, "dignity", dignity, "alarm", alarm, "score", score));
        }
        if (chapter >= MAX_CHAPTERS || alarm >= 10) {
            endGame();
        } else {
            nextChapter();
        }
    }

    private void endGame() {
        String ending;
        if (alarm >= 10) {
            ending = "Город узнал правду. Грейс увозят.";
        } else if (dignity > cruelty) {
            ending = "Грейс уходит из Догвиля свободной.";
        } else {
            ending = "Грейс остаётся.Ничего не меняется.";
        }
        server.broadcast(Msg.of(MsgType.END, "text", ending,
                "cruelty", cruelty, "dignity", dignity, "alarm", alarm, "score", score));
    }

    public static void main(String[] args) throws Exception {
            new Game().start();
        }
}