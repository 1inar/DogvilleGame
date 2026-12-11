package dogville.server;

import dogville.common.Action;
import dogville.common.Msg;
import dogville.common.MsgType;
import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class GameEngine implements ClientHandler.Listener {
    public static final int TICK_MS = 50;
    private static final int MAX_NAME = 16;
    private static final int MAX_CHAT = 200;
    private static final int START_CRUELTY = 20;
    private static final int START_DIGNITY = 70;
    private static final int ALARM_FOR_FINALE = 50;
    private static final int HARMONY_CRUELTY = 35;
    private static final int GRACE_GOAL_DIGNITY = 40;

    private enum Phase {
        LOBBY, INTRO, ROUND, VOTE, END
    }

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

    private static final class Vote {
        final String id;
        final String question;
        final String[] options;
        final int[][] effects;
        final String[] outcomes;
        final Set<Role> voters;
        final Map<Role, Integer> cast = new EnumMap<>(Role.class);

        Vote(String id, String question, String[] options, int[][] effects, String[] outcomes, Set<Role> voters) {
            this.id = id;
            this.question = question;
            this.options = options;
            this.effects = effects;
            this.outcomes = outcomes;
            this.voters = voters;
        }
    }

    private final int minPlayers;
    private final long introMs;
    private final long roundMs;
    private final long voteMs;
    private final int rounds;
    private final boolean earlyEnd;
    private final Map<ClientHandler, Player> players = new LinkedHashMap<>();
    private final Map<Role, Action> choices = new EnumMap<>(Role.class);
    private final Map<Role, Integer> scores = new EnumMap<>(Role.class);
    private final ScheduledExecutorService loop = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "game-loop");
        t.setDaemon(true);
        return t;
    });

    private Phase phase = Phase.LOBBY;
    private long phaseEnd;
    private long lastTick = System.nanoTime();
    private int chapter;
    private int round;
    private int cruelty;
    private int dignity;
    private int alarm;
    private Vote vote;

    public GameEngine(int minPlayers, boolean fast) {
        this(minPlayers,
                fast ? 3000 : 10_000,
                fast ? 12_000 : 90_000,
                fast ? 15_000 : 30_000,
                fast ? 2 : 5,
                fast);
    }

    public GameEngine(int minPlayers, long introMs, long roundMs, long voteMs, int rounds, boolean earlyEnd) {
        this.minPlayers = Math.max(1, Math.min(3, minPlayers));
        this.introMs = introMs;
        this.roundMs = roundMs;
        this.voteMs = voteMs;
        this.rounds = rounds;
        this.earlyEnd = earlyEnd;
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
            if (phase != Phase.LOBBY) {
                broadcast(Msg.of(MsgType.LEAVE, "role", p.role.name()));
            } else {
                broadcastLobby();
            }
            if (players.isEmpty()) {
                reset();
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

    private void reset() {
        phase = Phase.LOBBY;
        chapter = 0;
        round = 0;
        vote = null;
        choices.clear();
        scores.clear();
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
                if (phase != Phase.LOBBY) {
                    p.dx = clamp(msg.getInt("dx", 0));
                    p.dy = clamp(msg.getInt("dy", 0));
                }
                break;
            case ACTION:
                action(p, msg);
                break;
            case VOTE:
                castVote(p, msg);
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
        if (phase != Phase.LOBBY) {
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
        if (phase != Phase.LOBBY) {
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

    private int totalRounds() {
        return Story.CHAPTERS * rounds;
    }

    private void startGame() {
        cruelty = START_CRUELTY;
        dignity = START_DIGNITY;
        alarm = 0;
        scores.clear();
        choices.clear();
        vote = null;

        Msg start = Msg.of(MsgType.START, "players", players.size(), "chapters", Story.CHAPTERS, "rounds", rounds);
        for (Player p : players.values()) {
            Pose s = Town.spawn(p.role);
            p.x = s.x;
            p.y = s.y;
            p.facing = s.facing;
            p.dx = 0;
            p.dy = 0;
            p.sent = null;
            p.ready = false;
            scores.put(p.role, 0);
            start.put(p.role.name(), p.name);
        }
        broadcast(start);

        for (Player p : players.values()) {
            p.handler.send(Msg.of(MsgType.GOAL, "text", Story.goal(p.role, totalRounds())));
            publish(p, new Pose(p.x, p.y, p.facing, false));
        }
        broadcastStats();
        lastTick = System.nanoTime();
        startChapter(1);
    }

    private void startChapter(int n) {
        chapter = n;
        round = 0;
        phase = Phase.INTRO;
        phaseEnd = System.nanoTime() + introMs * 1_000_000L;
        broadcast(Msg.of(MsgType.CHAPTER, "n", n, "of", Story.CHAPTERS,
                "title", Story.TITLES[n - 1], "text", Story.INTROS[n - 1], "seconds", introMs / 1000));
    }

    private void startRound(int n) {
        round = n;
        choices.clear();
        phase = Phase.ROUND;
        phaseEnd = System.nanoTime() + roundMs * 1_000_000L;
        broadcast(Msg.of(MsgType.ROUND, "n", n, "of", rounds, "chapter", chapter, "seconds", roundMs / 1000));
    }

    private Player byRole(Role r) {
        for (Player p : players.values()) {
            if (p.role == r) {
                return p;
            }
        }
        return null;
    }

    private boolean available(Action a, Player p) {
        Player grace = byRole(Role.GRACE);
        if (a.loc == Action.Loc.WITH_GRACE && grace == null) {
            return false;
        }
        double gx = grace == null ? 0 : grace.x;
        double gy = grace == null ? 0 : grace.y;
        return a.isAvailable(p.x, p.y, gx, gy);
    }

    private void action(Player p, Msg msg) {
        if (phase != Phase.ROUND) {
            ack(p, msg.get("id", ""), false, "сейчас нельзя выбирать действие");
            return;
        }
        Action a = Action.parse(msg.get("id"));
        if (a == null || a.role != p.role) {
            ack(p, msg.get("id", ""), false, "такого действия нет");
            return;
        }
        if (!available(a, p)) {
            ack(p, a.name(), false, "Сейчас недоступно: " + a.hint);
            return;
        }
        choices.put(p.role, a);
        ack(p, a.name(), true, "Выбрано: " + a.label);
    }

    private void ack(Player p, String id, boolean ok, String text) {
        p.handler.send(Msg.of(MsgType.ACTION_ACK, "id", id, "ok", ok ? 1 : 0, "text", text));
    }

    private boolean allChosen() {
        for (Player p : players.values()) {
            if (!choices.containsKey(p.role)) {
                return false;

            }
        }
        return true;
    }

    private void resolveRound() {
        List<String> lines = new ArrayList<>();
        for (Player p : players.values()) {
            Action a = choices.get(p.role);
            if (a == null || !available(a, p)) {
                a = Action.passFor(p.role);
            }
            cruelty += a.dCruelty;
            dignity += a.dDignity;
            alarm += a.dAlarm;
            scores.merge(p.role, a.dScore, Integer::sum);
            if (!a.isPass()) {
                lines.add(p.role.title + " " + a.story + ".");
            }
        }

        dignity -= cruelty / 40;
        normalize();

        if (lines.isEmpty()) {
            lines.add("В городе тихо. Каждый занят своими делами.");
        }
        broadcast(Msg.of(MsgType.RESULT, "chapter", chapter, "round", round, "text", String.join("\n", lines)));
        broadcastStats();

        if (dignity <= 0) {
            endGame("BROKEN");
            return;
        }
        if (round < rounds) {
            startRound(round + 1);
            return;
        }
        if (chapter == Story.LAW_AFTER) {
            openVote(lawVote());
        } else if (chapter == Story.CHAPTERS) {
            finale();
        } else {
            startChapter(chapter + 1);
        }
    }

    private void normalize() {
        cruelty = Math.max(0, Math.min(100, cruelty));
        dignity = Math.max(0, Math.min(100, dignity));
        alarm = Math.max(0, Math.min(100, alarm));
    }

    private void finale() {
        if (alarm >= ALARM_FOR_FINALE) {
            openVote(finalVote());
        } else if (cruelty <= HARMONY_CRUELTY) {
            endGame("HARMONY");
        } else {
            endGame("ESCAPE");
        }
    }

    private Vote lawVote() {
        return new Vote("LAW",
                "Город собрался и решает: сделать ли труд Грейс обязательным каждый день?",
                new String[]{"Да, закрепим это законом", "Нет, оставим как есть"},
                new int[][]{{12, -6, 0}, {-8, 4, 0}},
                new String[]{"Закон принят. Работа Грейс отныне считается долгом.",
                        "Город решил ничего не менять. Пока."},
                EnumSet.allOf(Role.class));
    }

    private Vote finalVote() {
        Set<Role> voters = byRole(Role.GRACE) != null ? EnumSet.of(Role.GRACE) : EnumSet.allOf(Role.class);
        return new Vote("FINAL",
                "Тёмные машины у ворот. Теперь решает Грейс: что делать с городом?",
                new String[]{"Простить", "Покарать"},
                new int[][]{{0, 0, 0}, {0, 0, 0}},
                new String[]{"Грейс опускает руку.", "Грейс поднимает взгляд."},
                voters);
    }

    private void openVote(Vote v) {
        vote = v;
        phase = Phase.VOTE;
        phaseEnd = System.nanoTime() + voteMs * 1_000_000L;
        StringBuilder voters = new StringBuilder();

        for (Role r : v.voters) {
            if (!voters.isEmpty()) {
                voters.append(',');
            }
            voters.append(r.name());
        }
        broadcast(Msg.of(MsgType.VOTE_OPEN, "id", v.id, "question", v.question,
                "a", v.options[0], "b", v.options[1], "voters", voters, "seconds", voteMs / 1000));
    }

    private void castVote(Player p, Msg msg) {
        if (phase != Phase.VOTE || vote == null || !vote.id.equals(msg.get("id"))) {
            return;
        }
        if (!vote.voters.contains(p.role)) {
            ack(p, vote.id, false, "в этом голосовании решают другие");
            return;
        }
        int choice = msg.getInt("choice", -1);
        if (choice != 0 && choice != 1) {
            return;
        }
        vote.cast.put(p.role, choice);
        ack(p, vote.id, true, "Голос принят: " + vote.options[choice]);
    }

    private boolean allVoted() {
        for (Player p : players.values()) {
            if (vote.voters.contains(p.role) && !vote.cast.containsKey(p.role)) {
                return false;
            }
        }
        return true;
    }

    private void resolveVote() {
        Vote v = vote;
        int a = 0;
        int b = 0;

        for (Map.Entry<Role, Integer> e : v.cast.entrySet()) {
            if (players.values().stream().anyMatch(p -> p.role == e.getKey())) {
                if (e.getValue() == 0) {
                    a++;
                } else {
                    b++;
                }
            }
        }

        int choice = v.id.equals("FINAL") ? (b > a ? 1 : 0) : (a > b ? 0 : 1);
        cruelty += v.effects[choice][0];
        dignity += v.effects[choice][1];
        alarm += v.effects[choice][2];
        normalize();

        broadcast(Msg.of(MsgType.VOTE_RESULT, "id", v.id, "choice", choice, "text", v.outcomes[choice],
                "votes", a + "," + b));
        broadcastStats();
        vote = null;

        if (dignity <= 0) {
            endGame("BROKEN");
        } else if (v.id.equals("FINAL")) {
            endGame(choice == 0 ? "MERCY" : "JUDGMENT");
        } else {
            startChapter(chapter + 1);
        }
    }

    private void endGame(String key) {
        phase = Phase.END;
        Msg end = Msg.of(MsgType.END, "ending", key, "title", Story.endingTitle(key), "text", Story.endingText(key));
        for (Player p : players.values()) {
            boolean ok;
            if (p.role == Role.GRACE) {
                ok = !key.equals("BROKEN") && dignity >= GRACE_GOAL_DIGNITY;
            } else {
                ok = scores.getOrDefault(p.role, 0) >= totalRounds();
            }
            end.put("goal_" + p.role.name(), Story.goal(p.role, totalRounds()));
            end.put("ok_" + p.role.name(), ok ? 1 : 0);
            end.put("score_" + p.role.name(), scores.getOrDefault(p.role, 0));
        }
        broadcast(end);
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

            if (phase == Phase.LOBBY) {
                return;
            }
            movePlayers(dt);

            switch (phase) {
                case INTRO:
                    if (now >= phaseEnd) {
                        startRound(1);
                    }
                    break;
                case ROUND:
                    if (now >= phaseEnd || (earlyEnd && allChosen())) {
                        resolveRound();
                    }
                    break;
                case VOTE:
                    if (now >= phaseEnd || allVoted()) {
                        resolveVote();
                    }
                    break;
                default:
                    break;
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
    }

    private void movePlayers(double dt) {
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
    }

    private void publish(Player p, Pose pose) {
        p.sent = pose;
        broadcast(Msg.of(MsgType.POS, "role", p.role.name(), "p", pose.encode()));
     }

    private void broadcastStats() {
        broadcast(Msg.of(MsgType.STATE, "cruelty", cruelty, "dignity", dignity, "alarm", alarm));
        Msg s = Msg.of(MsgType.SCORE);

        for (Role r : Role.values()) {
            s.put(r.name(), scores.getOrDefault(r, 0));
        }
        broadcast(s);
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