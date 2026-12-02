package dogville.common;

import java.util.ArrayList;
import java.util.List;

public enum Action {
    G_HELP_TOM(Role.GRACE, "Помочь Тому", "Работа у Тома над его «иллюстрациями»", Loc.PLACE, Town.TOM,
            0, -2, 0, 1, "помогает Тому с его «иллюстрациями»"),
    G_HELP_CHUCK(Role.GRACE, "Собирать яблоки", "Тяжёлая работа в саду Чака", Loc.PLACE, Town.ORCHARD,
            2, -4, 0, 2, "с рассвета собирает яблоки в саду Чака"),
    G_REST(Role.GRACE, "Отдохнуть", "Передышка в Миссии", Loc.PLACE, Town.MISSION,
            1, 6, 0, 0, "отдыхает в Миссии, и город это замечает"),
    G_PROTEST(Role.GRACE, "Потребовать справедливости", "Сказать горожанам, что условия нечестны", Loc.ANY, -1,
            4, 3, 0, -1, "открыто требует справедливости, и горожанам это не нравится"),
    G_HIDE(Role.GRACE, "Затаиться в шахте", "Не попадаться никому на глаза", Loc.PLACE, Town.MINE,
            0, 1, -4, 0, "прячется у входа в шахту"),
    G_PASS(Role.GRACE, "Молча работать", "Не делать ничего особенного", Loc.ANY, -1,
            0, -1, 0, 0, "молча выполняет мелкую работу"),

    T_DEFEND(Role.TOM, "Заступиться за Грейс", "Нужно быть рядом с Грейс", Loc.WITH_GRACE, -1,
            -5, 2, 0, 1, "публично заступается за Грейс"),
    T_PREACH(Role.TOM, "Прочесть урок морали", "Собрать город и «проиллюстрировать» мораль", Loc.ANY, -1,
            -2, 0, 0, 2, "собирает город и читает урок морали"),
    T_ASK_MORE(Role.TOM, "Попросить об услуге", "Воспользоваться добротой Грейс", Loc.ANY, -1,
            3, -3, 0, 1, "просит Грейс ещё об одной маленькой услуге"),
    T_LETTER(Role.TOM, "Написать «Большому человеку»", "Рискованное письмо, о котором никто не знает", Loc.ANY, -1,
            0, 0, 10, 3, "тайком пишет письмо, которое лучше бы не отправлять"),
    T_PASS(Role.TOM, "Наблюдать", "Ничего не делать", Loc.ANY, -1,
            0, 0, 0, 0, "задумчиво наблюдает за городом"),

    C_DEMAND(Role.CHUCK, "Потребовать больше работы", "Нужно быть рядом с Грейс", Loc.WITH_GRACE, -1,
            5, -5, 0, 2, "требует от Грейс больше работы"),
    C_THREAT(Role.CHUCK, "Пригрозить полицией", "Нужно быть рядом с Грейс", Loc.WITH_GRACE, -1,
            3, -3, 5, 1, "напоминает Грейс про полицию"),
    C_BARGAIN(Role.CHUCK, "Договориться по-честному", "Предложить Грейс сделку на разумных условиях", Loc.ANY, -1,
            -2, 0, 0, 1, "предлагает Грейс сделку на разумных условиях"),
    C_PASS(Role.CHUCK, "Не вмешиваться", "Ничего не делать", Loc.ANY, -1,
            0, 0, 0, 0, "не вмешивается и занимается своими делами");

    public enum Loc {
        ANY, PLACE, WITH_GRACE
    }

    public final Role role;
    public final String label;
    public final String hint;
    public final Loc loc;
    public final int place;
    public final int dCruelty;
    public final int dDignity;
    public final int dAlarm;
    public final int dScore;
    public final String story;

    Action(Role role, String label, String hint, Loc loc, int place,
           int dCruelty, int dDignity, int dAlarm, int dScore, String story) {
        this.role = role;
        this.label = label;
        this.hint = hint;
        this.loc = loc;
        this.place = place;
        this.dCruelty = dCruelty;
        this.dDignity = dDignity;
        this.dAlarm = dAlarm;
        this.dScore = dScore;
        this.story = story;
    }

    public boolean isPass() {
        return name().endsWith("_PASS");
    }

    public static Action parse(String id) {
        if (id == null) {
            return null;
        }
        try {
            return valueOf(id.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static List<Action> forRole(Role role) {
        List<Action> list = new ArrayList<>();
        for (Action a : values()) {
            if (a.role == role) {
                list.add(a);
            }
        }
        return list;
    }

    public static Action passFor(Role role) {
        for (Action a : values()) {
            if (a.role == role && a.isPass()) {
                return a;
            }
        }
        throw new IllegalStateException("no pass action for " + role);
    }

    public boolean isAvailable(double x, double y, double graceX, double graceY) {
        switch (loc) {
            case PLACE:
                return Town.nearPlace(x, y) == place;
            case WITH_GRACE:
                return Town.nearEachOther(x, y, graceX, graceY);
            default:
                return true;
        }
    }
}