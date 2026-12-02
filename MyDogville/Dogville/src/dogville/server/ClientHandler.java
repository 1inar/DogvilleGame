package dogville.server;

import dogville.common.Msg;
import dogville.common.MsgType;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class ClientHandler {
    public interface Listener {
        void onMessage(ClientHandler from, Msg msg);

        void onDisconnect(ClientHandler from);
    }

    public static final int IDLE_TIMEOUT_MS = 45_000;
    public static final int MAX_QUEUE = 1000;

    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final String POISON = new String("close");

    private final int id = COUNTER.incrementAndGet();
    private final Socket socket;
    private final Listener listener;
    private final String address;
    private final BlockingQueue<String> out = new LinkedBlockingQueue<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean notified = new AtomicBoolean();

    public ClientHandler(Socket socket, Listener listener) {
        this.socket = socket;
        this.listener = listener;
        this.address = String.valueOf(socket.getRemoteSocketAddress());
    }

    public int id() {
        return id;
    }

    public String address() {
        return address;
    }

    public boolean isClosed() {
        return closed.get();
    }

    public void start() {
        Thread reader = new Thread(this::readLoop, "reader-" + id);
        Thread writer = new Thread(this::writeLoop, "writer-" + id);
        reader.setDaemon(true);
        writer.setDaemon(true);
        reader.start();
        writer.start();
    }

    public void send(Msg msg) {
        if (closed.get()) {
            return;
        }
        if (out.size() >= MAX_QUEUE) {
            close();
            return;
        }
        out.offer(msg.encode());
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        out.offer(POISON);
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    private void readLoop() {
        try {
            socket.setSoTimeout(IDLE_TIMEOUT_MS);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while (!closed.get() && (line = readLine(in)) != null) {
                if (line.isEmpty()) {
                    continue;
                }

                Msg msg;
                try {
                    msg = Msg.decode(line);
                } catch (Msg.ProtocolException e) {
                    send(Msg.of(MsgType.ERR, "code", "BAD_FORMAT", "text", e.getMessage()));
                    continue;
                }

                if (!msg.type.allowedFromClient()) {
                    send(Msg.of(MsgType.ERR, "code", "FORBIDDEN", "text", "клиент не может слать " + msg.type));
                    continue;
                }

                listener.onMessage(this, msg);
            }
        } catch (SocketTimeoutException e) {
        } catch (IOException e) {
        } finally {
            close();
            if (notified.compareAndSet(false, true)) {
                listener.onDisconnect(this);
            }
        }
    }

    private static String readLine(BufferedReader in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') {
                return sb.toString();
            }
            if (c != '\r') {
                sb.append((char) c);
            }
            if (sb.length() > Msg.MAX_LINE) {
                throw new IOException("слишком длинная строка");
            }
        }
        return null;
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
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            close();
        }
    }
}