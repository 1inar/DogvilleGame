package dogville.client;

import dogville.common.Action;
import dogville.common.Msg;
import dogville.common.MsgType;
import dogville.common.Pose;
import dogville.common.Role;
import dogville.common.Town;
import dogville.server.GameEngine;
import dogville.server.GameServer;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;
import java.util.List;

public final class GameRoot extends JPanel implements MenuPanel.Actions, NetworkClient.Listener {
    private static final double SNAP = 12;

    private final CardLayout cards = new CardLayout();
    final MenuPanel menu;
    final TownPanel town = new TownPanel();
    final StoryView story = new StoryView(town::pose);

    private volatile NetworkClient net;
    private volatile GameServer server;
    private volatile GameEngine engine;
    private Role me;
    private String pendingInfo = "";
    private boolean inGame;
    private double[] pos;
    private Pose.Facing face = Pose.Facing.DOWN;

    public GameRoot() {
        setLayout(cards);
        menu = new MenuPanel(this);
        add(menu, "menu");
        add(town, "town");
        town.setOverlay(story);

        for (int i = 1; i <= 9; i++) {

            int n = i;
            town.bindKey(KeyEvent.VK_0 + i, () -> digit(n));
        }
    }

    @Override
    public void host(String name, Role role, int port, boolean solo, boolean fast) {
        Thread t = new Thread(() -> {
            GameEngine e = null;
            GameServer s = null;
            boolean started = false;
            try {

                e = new GameEngine(solo ? 1 : 3, fast);
                s = new GameServer(port, e);
                s.start();
                started = true;
                engine = e;
                server = s;

                NetworkClient c = NetworkClient.connect("127.0.0.1", s.port());
                attach(c, name, role, "Порт " + s.port() + ". Друзья подключаются к вашему адресу: " + localAddress());
            } catch (IOException ex) {
                if (started) {
                    s.stop();
                }
                if (e != null) {
                    e.stop();
                }
                engine = null;
                server = null;

                fail("Не удалось запустить сервер: " + ex.getMessage());
            }
        }, "host-start");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void join(String name, Role role, String host, int port) {
        Thread t = new Thread(() -> {
            try {

                NetworkClient c = NetworkClient.connect(host, port);
                attach(c, name, role, "Вы подключены к " + host + ":" + port);
            } catch (IOException ex) {
                fail("Не удалось подключиться: " + ex.getMessage());
            }
        }, "join-start");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void ready(boolean on) {
        NetworkClient c = net;
        if (c != null) {
            c.send(Msg.of(MsgType.READY, "on", on ? 1 : 0));
        }
    }

    public void shutdown() {
        NetworkClient c = net;
        net = null;
        if (c != null) {
            c.close();
        }
        stopServer();
        town.stop();
    }

    private void attach(NetworkClient c, String name, Role role, String infoText) {
        SwingUtilities.invokeLater(() -> {
            net = c;
            me = role;
            pendingInfo = infoText;
            c.start(this);
            c.send(Msg.of(MsgType.JOIN, "name", name, "role", role.name()));
        });
    }

    private void fail(String text) {
        SwingUtilities.invokeLater(() -> {
            menu.setStatus(text);
            menu.setBusy(false);
        });
    }

    private void stopServer() {
        GameServer s = server;
        GameEngine e = engine;
        server = null;
        engine = null;

        if (s != null) {
            s.stop();

        }
        if (e != null) {
            e.stop();
        }
    }

    @Override
    public void onMessage(Msg m) {
        switch (m.type) {

            case JOIN_OK:
                menu.showLobby(pendingInfo);
                break;
            case JOIN_ERR:
                leave(m.get("text", "вход отклонён"));
                break;
            case LOBBY:
                menu.updateLobby(m, me);
                break;
            case START:
                startGame(m);
                break;
            case GOAL:
                story.onGoal(m);
                break;
            case CHAPTER:
                story.onChapter(m);
                town.setStory(story.chapter(), story.cruelty());
                break;
            case ROUND:
                story.onRound(m);
                break;
            case RESULT:
                story.onResult(m);
                break;
            case STATE:
                story.onState(m);
                town.setStory(story.chapter(), story.cruelty());
                break;
            case SCORE:
                story.onScore(m);
                break;
            case ACTION_ACK:
                story.onAck(m);
                break;
            case VOTE_OPEN:
                story.onVoteOpen(m);
                break;
            case VOTE_RESULT:
                story.onVoteResult(m);
                break;
            case END:
                story.onEnd(m);
                break;
            case POS:
                onPos(m);
                break;
            case LEAVE:
                Role r = Role.parse(m.get("role"));
                if (r != null && inGame) {
                    town.removePose(r);
                }
                break;
            case ERR:
                menu.setStatus("Сервер: " + m.get("text", "ошибка"));
                break;
            default:
                break;
        }
    }

    @Override

    public void onClosed(String reason) {
        if (net == null) {
            return;
        }
        leave("Соединение потеряно: " + reason);
    }

    private void leave(String text) {
        NetworkClient c = net;
        net = null;
        if (c != null) {
            c.close();
        }
        stopServer();
        inGame = false;
        town.stop();
        cards.show(this, "menu");
        menu.showConnect();
        menu.setStatus(text);
    }

    private void startGame(Msg m) {

        story.reset(me);
        story.onStart(m);
        inGame = true;
        pos = null;
        face = Pose.Facing.DOWN;
        town.clear();
        town.setLocalRole(me);

        town.setInputListener((dx, dy) -> {
            NetworkClient c = net;
            if (c != null) {
                c.send(Msg.of(MsgType.MOVE, "dx", dx, "dy", dy));
            }
        });

        town.setUpdater(this::predict);
        town.setStory(0, 20);
        cards.show(this, "town");
        town.start();
        SwingUtilities.invokeLater(town::requestFocusInWindow);
    }

    private void digit(int n) {
        NetworkClient c = net;
        if (c == null || !inGame) {
            return;
        }

        if (story.voteOpenForMe()) {
            if (n > 2) {
                return;
            }
            story.markVote(n - 1);
            c.send(Msg.of(MsgType.VOTE, "id", story.voteId(), "choice", n - 1));
        } else if (story.roundOpen()) {

            List<Action> list = Action.forRole(me);
            if (n <= list.size()) {
                c.send(Msg.of(MsgType.ACTION, "id", list.get(n - 1).name()));
            }
        }
    }

    private void onPos(Msg m) {
        Role r = Role.parse(m.get("role"));
        Pose p = Pose.parse(m.get("p"));

        if (r == null || p == null || !inGame) {
            return;
        }
        if (r != me) {
            town.setPose(r, p);
            return;
        }
        if (pos == null) {
            pos = new double[]{p.x, p.y};
            face = p.facing;
            town.setPose(r, p);
            return;
        }

        boolean idle = town.dx() == 0 && town.dy() == 0;

        if (idle || Math.hypot(p.x - pos[0], p.y - pos[1]) > SNAP) {
            pos[0] = p.x;
            pos[1] = p.y;
        }
    }

    private void predict(double dt) {
        if (pos == null) {
            return;
        }

        int dx = town.dx();
        int dy = town.dy();
        double[] n = Town.step(pos[0], pos[1], dx, dy, dt);
        boolean moved = n[0] != pos[0] || n[1] != pos[1];

        pos[0] = n[0];
        pos[1] = n[1];

        if (dx != 0 || dy != 0) {
            face = Pose.Facing.of(dx, dy, face);
        }
        town.setPose(me, new Pose(pos[0], pos[1], face, moved));
    }

    private static String localAddress() {
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            while (nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }

                Enumeration<InetAddress> as = ni.getInetAddresses();
                while (as.hasMoreElements()) {
                    InetAddress a = as.nextElement();
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) {
                        return a.getHostAddress();
                    }
                }
            }
        } catch (IOException ignored) {
        }
        return "(узнайте IP командой ipconfig или ifconfig)";
    }
}