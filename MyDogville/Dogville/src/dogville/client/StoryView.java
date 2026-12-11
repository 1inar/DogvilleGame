package dogville.client;

import dogville.common.Action;
import dogville.common.Msg;
import dogville.common.Pose;
import dogville.common.Role;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class StoryView implements TownPanel.Overlay {
    private static final long LOG_NANOS = 16_000_000_000L;
    private static final long TOAST_NANOS = 3_500_000_000L;

    private final Function<Role, Pose> poses;
    private Role me;
    private int chapters = 9;
    private int chapter;
    private int round;
    private int rounds;
    private String chapterTitle = "";
    private String chapterText = "";
    private boolean intro;
    private long roundEnd;
    private boolean roundOpen;
    private int cruelty;
    private int dignity;
    private int alarm;
    private final Map<Role, Integer> scores = new EnumMap<>(Role.class);
    private String goal = "";
    private Action selected;
    private String toast = "";
    private boolean toastBad;
    private long toastAt;
    private String logText = "";
    private long logAt;

    private String voteId;
    private String voteQuestion = "";
    private String[] voteOptions = {"", ""};
    private boolean voteMine;
    private long voteEnd;
    private int voteChoice = -1;

    private Msg ending;

    public StoryView(Function<Role, Pose> poses) {

        this.poses = poses;
    }

    public void reset(Role me) {
        this.me = me;
        chapter = 0;
        round = 0;
        intro = false;
        roundOpen = false;
        cruelty = 20;
        dignity = 70;
        alarm = 0;
        scores.clear();
        goal = "";
        selected = null;
        toast = "";
        logText = "";
        voteId = null;
        ending = null;
    }

    public int chapter() {
        return chapter;
    }

    public int cruelty() {
        return cruelty;
    }

    public boolean roundOpen() {
        return roundOpen;
    }

    public boolean voteOpenForMe() {
        return voteId != null && voteMine;
    }

    public String voteId() {
        return voteId;
    }

    public void onStart(Msg m) {
        chapters = m.getInt("chapters", 9);
        rounds = m.getInt("rounds", 5);
    }

    public void onGoal(Msg m) {
        goal = m.get("text", "");
    }

    public void onChapter(Msg m) {
        chapter = m.getInt("n", chapter);
        chapters = m.getInt("of", chapters);
        chapterTitle = m.get("title", "");
        chapterText = m.get("text", "");
        intro = true;
        roundOpen = false;
        round = 0;
    }

    public void onRound(Msg m) {
        round = m.getInt("n", 1);
        rounds = m.getInt("of", rounds);
        roundEnd = System.nanoTime() + m.getInt("seconds", 90) * 1_000_000_000L;
        roundOpen = true;
        intro = false;
        selected = null;
    }

    public void onResult(Msg m) {
        logText = m.get("text", "");
        logAt = System.nanoTime();
        roundOpen = false;
    }

    public void onState(Msg m) {
        cruelty = m.getInt("cruelty", cruelty);
        dignity = m.getInt("dignity", dignity);
        alarm = m.getInt("alarm", alarm);
    }

    public void onScore(Msg m) {
        for (Role r : Role.values()) {
            scores.put(r, m.getInt(r.name(), scores.getOrDefault(r, 0)));
        }
    }

    public void onAck(Msg m) {
        boolean ok = "1".equals(m.get("ok"));
        toast = m.get("text", "");
        toastBad = !ok;
        toastAt = System.nanoTime();
        if (ok && m.get("id") != null && voteId == null) {
            selected = Action.parse(m.get("id"));
        }
    }

    public void onVoteOpen(Msg m) {
        voteId = m.get("id");
        voteQuestion = m.get("question", "");
        voteOptions = new String[]{m.get("a", ""), m.get("b", "")};
        voteMine = me != null && m.get("voters", "").contains(me.name());
        voteEnd = System.nanoTime() + m.getInt("seconds", 30) * 1_000_000_000L;
        voteChoice = -1;
        roundOpen = false;
        intro = false;
    }

    public void onVoteResult(Msg m) {
        voteId = null;
        logText = m.get("text", "");
        logAt = System.nanoTime();
    }

    public void onEnd(Msg m) {
        ending = m;
        roundOpen = false;
        voteId = null;
    }

    public void markVote(int choice) {
        voteChoice = choice;
    }

    @Override
    public void paint(Graphics2D g, int w, int h) {
        if (me == null || chapter == 0) {
            return;
        }
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        long now = System.nanoTime();
        int left = drawStats(g, 12, 64);
        drawGoal(g, 12, left + 8);

        if (roundOpen) {
            drawTimer(g, w, now);
            drawActions(g, w, 120);
        }

        drawToast(g, w, h, now);
        drawLog(g, w, now);

        if (intro && ending == null) {
            drawIntro(g, w, h);
        }
        if (voteId != null) {
            drawVote(g, w, h, now);
        }
        if (ending != null) {
            drawEnding(g, w, h);
        }
    }

    private int drawStats(Graphics2D g, int x, int y) {
        int pw = 310;
        int ph = 154;
        Art.panel(g, x, y, pw, ph, 3);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));

        int tx = x + 24;
        int ty = y + 34;

        bar(g, tx, ty, "Жестокость", cruelty, new Color(0xC0453A));
        bar(g, tx, ty + 30, "Достоинство", dignity, new Color(0x4C9A45));
        bar(g, tx, ty + 60, "Тревога", alarm, new Color(0x4F6FB0));

        g.setColor(Art.INK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        StringBuilder sb = new StringBuilder("Очки: ");
        for (Role r : Role.values()) {
            sb.append(r.title).append(' ').append(scores.getOrDefault(r, 0)).append("   ");
        }
        g.drawString(sb.toString().trim(), tx, ty + 100);
        return y + ph;
    }

    private void bar(Graphics2D g, int x, int y, String label, int value, Color c) {
        g.setColor(Art.INK);
        g.drawString(label, x, y);

        int bx = x + 104;
        int bw = 150;
        int val = Math.max(0, Math.min(100, value));

        g.setColor(Art.WOOD_DARK);
        g.fillRect(bx - 2, y - 13, bw + 4, 18);
        g.setColor(new Color(0xD9C48F));
        g.fillRect(bx, y - 11, bw, 14);
        g.setColor(c);
        g.fillRect(bx, y - 11, bw * val / 100, 14);
        g.setColor(new Color(255, 255, 255, 70));
        g.fillRect(bx, y - 11, bw * val / 100, 4);
    }


    private void drawGoal(Graphics2D g, int x, int y) {

        if (goal.isEmpty()) {
            return;
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();
        List<String> lines = wrap(goal, fm, 310 - 56);
        int ph = 66 + lines.size() * 17;

        Art.panel(g, x, y, 310, ph, 3);
        g.setColor(Art.WOOD_MID);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.drawString("Твоя тайная цель", x + 24, y + 32);

        g.setColor(Art.INK);

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        int ly = y + 52;
        for (String l : lines) {
            g.drawString(l, x + 24, ly);
            ly += 17;
        }
    }

    private void drawTimer(Graphics2D g, int w, long now) {
        long secs = Math.max(0, (roundEnd - now) / 1_000_000_000L);
        String text = "Раунд " + round + "/" + rounds + "   " + secs / 60 + ":" + String.format("%02d", secs % 60);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        FontMetrics fm = g.getFontMetrics();
        int pw = fm.stringWidth(text) + 48;

        Art.panel(g, w - pw - 12, 64, pw, 44, 3);
        g.setColor(secs <= 10 ? new Color(0xB03020) : Art.INK);
        g.drawString(text, w - pw + 12, 92);

    }

    private void drawActions(Graphics2D g, int w, int y) {
        List<Action> list = Action.forRole(me);
        int pw = 330;
        int rowH = 44;
        int ph = 62 + list.size() * rowH;
        int x = w - pw - 12;

        Art.panel(g, x, y, pw, ph, 3);
        g.setColor(Art.WOOD_MID);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        g.drawString("Что делает " + me.title + "? (клавиши 1–" + list.size() + ")", x + 24, y + 34);

        Pose mine = poses.apply(me);
        Pose grace = poses.apply(Role.GRACE);

        for (int i = 0; i < list.size(); i++) {
            Action a = list.get(i);
            boolean ok = mine != null && (a.loc != Action.Loc.WITH_GRACE || grace != null)
                    && a.isAvailable(mine.x, mine.y, grace == null ? 0 : grace.x, grace == null ? 0 : grace.y);
            int ry = y + 46 + i * rowH;

            if (a == selected) {
                g.setColor(new Color(0xF2C94C));
                g.fillRect(x + 20, ry, pw - 40, rowH - 4);
            }

            g.setColor(ok ? Art.INK : new Color(0x9A8A6A));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            g.drawString((i + 1) + ". " + a.label, x + 28, ry + 17);

            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            String hint = ok ? a.hint : "недоступно: " + a.hint;
            FontMetrics fm = g.getFontMetrics();
            g.drawString(clip(hint, fm, pw - 60), x + 28, ry + 33);
        }
    }

    private void drawToast(Graphics2D g, int w, int h, long now) {
        if (toast.isEmpty() || now - toastAt > TOAST_NANOS) {
            return;
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        FontMetrics fm = g.getFontMetrics();
        int pw = fm.stringWidth(toast) + 56;
        int y = h - 270;
        int x = Math.max(12, (w - 342 - pw) / 2);

        Art.panel(g, x, y, pw, 46, 3);
        g.setColor(toastBad ? new Color(0xB03020) : Art.INK);
        g.drawString(toast, x + 28, y + 30);
    }

    private void drawLog(Graphics2D g, int w, long now) {
        if (logText.isEmpty() || now - logAt > LOG_NANOS) {
            return;
        }
        int pw = Math.min(w - 700, 620);
        if (pw < 260) {
            return;
        }
        int x = (w - pw) / 2;

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        FontMetrics fm = g.getFontMetrics();
        List<String> lines = new ArrayList<>();
        for (String part : logText.split("\n")) {
            lines.addAll(wrap(part, fm, pw - 56));
        }

        int ph = 56 + lines.size() * 20;
        Art.panel(g, x, 64, pw, ph, 3);

        g.setColor(Art.WOOD_MID);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.drawString("В городе", x + 24, 92);

        g.setColor(Art.INK);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        int ly = 114;
        for (String l : lines) {
            g.drawString(l, x + 24, ly);
            ly += 20;
        }
    }

    private void dim(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRect(0, 0, w, h);
    }

    private void drawIntro(Graphics2D g, int w, int h) {

        dim(g, w, h);
        int pw = Math.min(w - 80, 760);

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        List<String> body = wrap(chapterText, g.getFontMetrics(), pw - 80);
        int ph = 170 + body.size() * 26;
        int x = (w - pw) / 2;
        int y = (h - ph) / 2;

        Art.panel(g, x, y, pw, ph, 4);

        g.setColor(Art.WOOD_MID);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.drawString("Глава " + chapter + " из " + chapters, x + 40, y + 52);

        g.setColor(Art.INK);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 38));
        g.drawString(chapterTitle, x + 40, y + 100);

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        int ly = y + 144;
        for (String l : body) {
            g.drawString(l, x + 40, ly);
            ly += 26;
        }
    }

    private void drawVote(Graphics2D g, int w, int h, long now) {
        dim(g, w, h);
        int pw = Math.min(w - 80, 760);
        int ph = 360;
        int x = (w - pw) / 2;
        int y = (h - ph) / 2;

        Art.panel(g, x, y, pw, ph, 4);

        long secs = Math.max(0, (voteEnd - now) / 1_000_000_000L);
        g.setColor(Art.WOOD_MID);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.drawString("Голосование · осталось " + secs + " с", x + 40, y + 52);

        g.setColor(Art.INK);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 26));
        FontMetrics fm = g.getFontMetrics();
        int ly = y + 94;
        for (String l : wrap(voteQuestion, fm, pw - 80)) {
            g.drawString(l, x + 40, ly);

            ly += 34;
        }

        ly += 12;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        for (int i = 0; i < 2; i++) {
            if (voteMine && voteChoice == i) {
                g.setColor(new Color(0xF2C94C));
                g.fillRect(x + 36, ly - 24, pw - 72, 36);
            }
            g.setColor(voteMine ? Art.INK : new Color(0x9A8A6A));
            g.drawString((i + 1) + ". " + voteOptions[i], x + 48, ly);
            ly += 46;
        }

        g.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 15));
        g.setColor(Art.WOOD_MID);
        g.drawString(voteMine ? "Нажми 1 или 2. Выбор можно менять до конца времени." : "В этом голосовании решают другие. Ждём.",
                x + 40, y + ph - 34);
    }

    private void drawEnding(Graphics2D g, int w, int h) {
        dim(g, w, h);
        int pw = Math.min(w - 60, 820);
        int ph = 480;
        int x = (w - pw) / 2;
        int y = Math.max(10, (h - ph) / 2);

        Art.panel(g, x, y, pw, ph, 4);

        g.setColor(Art.WOOD_MID);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.drawString("Финал", x + 40, y + 52);

        g.setColor(Art.INK);
        g.setFont(new Font(Font.SERIF, Font.BOLD, 36));
        g.drawString(ending.get("title", ""), x + 40, y + 98);

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        FontMetrics fm = g.getFontMetrics();
        int ly = y + 138;
        for (String l : wrap(ending.get("text", ""), fm, pw - 80)) {
            g.drawString(l, x + 40, ly);
            ly += 24;
        }

        ly += 10;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        for (Role r : Role.values()) {
            if (!ending.has("ok_" + r.name())) {
                continue;
            }
            boolean ok = "1".equals(ending.get("ok_" + r.name()));
            g.setColor(ok ? new Color(0x2F7A2F) : new Color(0xA03020));
            g.drawString((ok ? "✔ " : "✘ ") + r.title + " · очки " + ending.get("score_" + r.name(), "0")
                    + (ok ? ": цель выполнена" : ": цель не выполнена"), x + 40, ly);
            ly += 22;

            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            g.setColor(Art.INK);
            for (String l : wrap(ending.get("goal_" + r.name(), ""), g.getFontMetrics(), pw - 100)) {
                g.drawString(l, x + 60, ly);
                ly += 17;
            }
            ly += 8;
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        }
    }

    private static String clip(String s, FontMetrics fm, int width) {
        if (fm.stringWidth(s) <= width) {
            return s;
        }
        while (s.length() > 1 && fm.stringWidth(s + "…") > width) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }

    private static List<String> wrap(String text, FontMetrics fm, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();

        for (String word : text.split(" ")) {
            String next = cur.length() == 0 ? word : cur + " " + word;
            if (fm.stringWidth(next) > width && !cur.isEmpty()) {
                lines.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(next);
            }
        }

        if (!cur.isEmpty()) {
            lines.add(cur.toString());
        }
        return lines;
    }
}