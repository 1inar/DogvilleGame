package dogville.common;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Msg {
    public static final int MAX_LINE = 4096;

    public final MsgType type;
    private final Map<String, String> fields = new LinkedHashMap<>();

    public Msg(MsgType type) {
        this.type = type;
    }

    public static Msg of(MsgType type, Object... kv) {
        Msg m = new Msg(type);
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }

    public Msg put(String key, Object value) {
        fields.put(key, String.valueOf(value));
        return this;
    }

    public boolean has(String key) {
        return fields.containsKey(key);
    }

    public String get(String key) {
        return fields.get(key);
    }

    public String get(String key, String def) {
        String v = fields.get(key);
        return v == null ? def : v;
    }

    public Map<String, String> fields() {
        return fields;
    }

    public int getInt(String key, int def) {
        String v = fields.get(key);
        if (v == null) {
            return def;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public String encode() {
        StringBuilder sb = new StringBuilder(type.name());
        for (Map.Entry<String, String> e : fields.entrySet()) {
            sb.append('|').append(e.getKey()).append('=').append(escape(e.getValue()));
        }
        return sb.toString();
    }

    public static Msg decode(String line) throws ProtocolException {
        if (line == null || line.isEmpty()) {
            throw new ProtocolException("пустая строка");
        }
        if (line.length() > MAX_LINE) {
            throw new ProtocolException("строка длиннее " + MAX_LINE);
        }

        int p = line.indexOf('|');
        String typeName = p < 0 ? line : line.substring(0, p);
        MsgType t;
        try {
            t = MsgType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            throw new ProtocolException("неизвестный тип: " + typeName);
        }

        Msg m = new Msg(t);
        while (p >= 0) {
            int next = line.indexOf('|', p + 1);
            String token = next < 0 ? line.substring(p + 1) : line.substring(p + 1, next);
            int eq = token.indexOf('=');
            if (eq <= 0) {
                throw new ProtocolException("ожидалось ключ=значение: " + token);
            }
            m.fields.put(token.substring(0, eq), unescape(token.substring(eq + 1)));
            p = next;
        }
        return m;
    }

    static String escape(String s) {
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\':
                    b.append("\\\\");
                    break;
                case '|':
                    b.append("\\p");
                    break;
                case '=':
                    b.append("\\e");
                    break;
                case '\n':
                    b.append("\\n");
                    break;
                case '\r':
                    b.append("\\r");
                    break;
                default:
                    b.append(c);
            }
        }
        return b.toString();
    }

    static String unescape(String s) throws ProtocolException {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\') {
                b.append(c);
                continue;
            }
            if (++i >= s.length()) {
                throw new ProtocolException("обрыв экранирования");
            }
            switch (s.charAt(i)) {
                case '\\':
                    b.append('\\');
                    break;
                case 'p':
                    b.append('|');
                    break;
                case 'e':
                    b.append('=');
                    break;
                case 'n':
                    b.append('\n');
                    break;
                case 'r':
                    b.append('\r');
                    break;
                default:
                    throw new ProtocolException("неверная escape-последовательность");
            }
        }
        return b.toString();
    }

    @Override
    public String toString() {
        return encode();
    }

    public static class ProtocolException extends Exception {
        public ProtocolException(String m) {
            super(m);
        }
    }
}