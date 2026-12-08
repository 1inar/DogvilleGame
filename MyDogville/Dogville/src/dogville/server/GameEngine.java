package dogville.server;

import dogville.common.Msg;
import dogville.common.MsgType;
import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class GameEngine implements ClientHandler.Listener {
    public static final int TICK_MS = 50;
    private static final int MAX_NAME = 16;
    private static final int MAX_CHAT = 200;

    private static final class Player {

        final ClientHandler handler;
        final Role role;
        final String name;
        boolean ready;
        int dx, dy;
        double x, y;
        Pose.Facing facing = Pose.Facing.DOWN;
        Pose sent;

        Player(ClientHandler handler, Role role, String name) {
            this.handler = handler;
            this.role = role;
            this.name = name;
        }
    }

    private final int minPlayers;
    private final Map<ClientHandler, Player> players = new LinkedHashMap<>();
    private final ScheduledExecutorService loop = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "game-loop");
        t.setDaemon(true);
        return t;
    });
    private boolean playing;
    private long lastTick = System.nanoTime();

    public GameEngine(int minPlayers) {
        this.minPlayers = Math.max(1, Math.min(3, minPlayers));

        loop.scheduleAtFixedRate(this::tick, TICK_MS, TICK_MS, TimeUnit.MILLISECONDS);
    }

    public void stop() {
        loop.shutdownNow();
    }

    @Override
    public void onMessage(ClientHandler from, Msg msg) {
        run(() -> handle(from, msg));
    }

    @Override
    public void onDisconnect(ClientHandler from) {
        run(() -> {
            Player p = players.remove(from);
            if (p == null) {
                return;
            }
            if (playing) {
                broadcast(Msg.of(MsgType.LEAVE, "role", p.role.name()));
            } else {
                broadcastLobby();
            }
            if (players.isEmpty()) {
                playing = false;
            }
        });
    }

    private void run(Runnable r) {
        try {
            loop.execute(() -> {
                try {
                    r.run();
                } catch (RuntimeException e) {
                    e.printStackTrace();
                }
            });
        } catch (RejectedExecutionException ignored) {

        }
    }

    private void handle(ClientHandler from, Msg msg) {
        if (msg.type == MsgType.PING) {
            from.send(Msg.of(MsgType.PONG));
            return;
        }


        if (msg.type == MsgType.JOIN) {
            join(from, msg);
            return;
        }

        Player p = players.get(from);
        if (p == null) {

            from.send(Msg.of(MsgType.ERR, "code", "NOT_JOINED", "text", "сначала нужно войти в игру"));
            return;
        }

        switch (msg.type) {
            case READY:
                ready(p, msg);
                break;
            case MOVE:

                if (playing) {
                    p.dx = clamp(msg.getInt("dx", 0));
                    p.dy = clamp(msg.getInt("dy", 0));
                }
                break;
            case CHAT:
                chat(p, msg);
                break;
            case LEAVE:
                from.close();
                break;
            default:
                from.send(Msg.of(MsgType.ERR, "code", "UNEXPECTED", "text", "это сообщение сейчас не нужно"));
        }

    }

    private static int clamp(int v) {
        return Math.max(-1, Math.min(1, v));
    }

    private void join(ClientHandler from, Msg msg) {
        if (players.containsKey(from)) {
            from.send(Msg.of(MsgType.ERR, "code", "ALREADY", "text", "вы уже в игре"));
            return;
        }
        if (playing) {
            from.send(Msg.of(MsgType.JOIN_ERR, "text", "игра уже идёт"));
            return;
        }

        Role role = Role.parse(msg.get("role"));
        if (role == null) {
            from.send(Msg.of(MsgType.JOIN_ERR, "text", "неизвестная роль"));
            return;
        }

        for (Player q : players.values()) {
            if (q.role == role) {
                from.send(Msg.of(MsgType.JOIN_ERR, "text", "роль «" + role.title + "» уже занята"));
                return;
            }
        }

        String name = msg.get("name", "").trim();
        if (name.length() > MAX_NAME) {
            name = name.substring(0, MAX_NAME);
        }
        if (name.isEmpty()) {
            name = role.title;
         }

        players.put(from, new Player(from, role, name));
        from.send(Msg.of(MsgType.JOIN_OK, "role", role.name()));
        broadcastLobby();
    }

    private void ready(Player p, Msg msg) {
        if (playing) {
            return;
        }
        p.ready = !"0".equals(msg.get("on", "1"));
        broadcastLobby();

        if (players.size() < minPlayers) {
            return;
        }


        for (Player q : players.values()) {
            if (!q.ready) {
                  return;
            }
        }
        startGame();
    }

    private void startGame() {
        playing = true;
        Msg start = Msg.of(MsgType.START, "players", players.size());

        for (Player p : players.values()) {
                Pose s = Town.spawn(p.role);
            p.x = s.x;
            p.y = s.y;
            p.facing = s.facing;
            p.dx = 0;
            p.dy = 0;
            p.sent = null;
            start.put(p.role.name(), p.name);
        }
        broadcast(start);

         for (Player p : players.values()) {
            publish(p, new Pose(p.x, p.y, p.facing, false));
        }
        lastTick = System.nanoTime();
    }

    private void chat(Player p, Msg msg) {
        String text = msg.get("text", "").trim();
        if (text.isEmpty()) {
            return;
        }
        if (text.length() > MAX_CHAT) {
            text = text.substring(0, MAX_CHAT);
        }
        broadcast(Msg.of(MsgType.CHAT, "from", p.role.name(), "text", text));
    }

    private void tick() {
        try {
            long now = System.nanoTime();
            double dt = Math.min(0.1, (now - lastTick) / 1e9);
            lastTick = now;

            if (!playing) {
                return;
            }

            for (Player p : players.values()) {
                boolean moved = false;
                if (p.dx != 0 || p.dy != 0) {
                    double[] n = Town.step(p.x, p.y, p.dx, p.dy, dt);
                    moved = n[0] != p.x || n[1] != p.y;
                    p.x = n[0];
                    p.y = n[1];
                    p.facing = Pose.Facing.of(p.dx, p.dy, p.facing);
                }

                    Pose pose = new Pose(p.x, p.y, p.facing, moved);
                if (!pose.equals(p.sent)) {
                    publish(p, pose);
                }
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
    }

    private void publish(Player p, Pose pose) {
        p.sent = pose;
        broadcast(Msg.of(MsgType.POS, "role", p.role.name(), "p", pose.encode()));
    }

     private void broadcastLobby() {
        Msg m = Msg.of(MsgType.LOBBY, "need", minPlayers);
        for (Role r : Role.values()) {
            m.put(r.name(), "");
            m.put(r.name() + "_R", 0);
        }

        for (Player p : new ArrayList<>(players.values())) {
            m.put(p.role.name(), p.name);
            m.put(p.role.name() + "_R", p.ready ? 1 : 0);
        }
        broadcast(m);
    }

    private void broadcast(Msg msg) {
        List<Player> list = new ArrayList<>(players.values());
        for (Player p : list) {
            p.handler.send(msg);
        }
    }
}