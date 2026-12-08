package dogville.client;

import dogville.common.Msg;
import dogville.common.MsgType;

import javax.swing.SwingUtilities;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public final class NetworkClient {
    public interface Listener {
        void onMessage(Msg msg);

        void onClosed(String reason);
    }

    public static final int CONNECT_TIMEOUT_MS = 5000;
    public static final int PING_MS = 10_000;
    private static final String POISON = new String("close");

    private final Socket socket;
    private final BlockingQueue<String> out = new LinkedBlockingQueue<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile Listener listener;

    private NetworkClient(Socket socket) {
        this.socket = socket;
    }

    public static NetworkClient connect(String host, int port) throws IOException {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            s.setTcpNoDelay(true);
        } catch (IOException e) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
            throw e;
        }
        return new NetworkClient(s);
    }

    public void start(Listener l) {
        this.listener = l;
        daemon(this::readLoop, "net-reader").start();
        daemon(this::writeLoop, "net-writer").start();
        daemon(this::pingLoop, "net-ping").start();
    }

    public void send(Msg msg) {
        if (!closed.get()) {
            out.offer(msg.encode());
        }
    }

    public void close() {
        close("соединение закрыто");
    }

    private static Thread daemon(Runnable r, String name) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);
        return t;
    }

    private void close(String why) {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        out.offer(POISON);
        try {
            socket.close();
        } catch (IOException ignored) {
        }
        Listener l = listener;
        if (l != null) {
            SwingUtilities.invokeLater(() -> l.onClosed(why));
        }
    }

    private void readLoop() {
        String why = "сервер закрыл соединение";
        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isEmpty()) {
                    continue;
                }
                Msg msg;
                try {
                    msg = Msg.decode(line);
                } catch (Msg.ProtocolException e) {
                    continue;
                }
                Listener l = listener;
                SwingUtilities.invokeLater(() -> l.onMessage(msg));
            }
        } catch (IOException e) {
            why = "обрыв связи";
        } finally {
            close(why);
        }
    }

    private void writeLoop() {
        try {
            BufferedWriter w = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            while (true) {
                String line = out.take();
                if (line == POISON) {
                    break;
                }
                w.write(line);
                w.write('\n');
                if (out.isEmpty()) {
                    w.flush();
                }
            }
        } catch (IOException e) {
            close("не удалось отправить данные");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void pingLoop() {
        try {
            while (!closed.get()) {
                Thread.sleep(PING_MS);
                send(Msg.of(MsgType.PING));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}