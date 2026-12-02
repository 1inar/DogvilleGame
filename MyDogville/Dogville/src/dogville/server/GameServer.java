package dogville.server;

import dogville.common.Msg;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class GameServer implements ClientHandler.Listener {
    public static final int MAX_CONNECTIONS = 16;

    private final int requestedPort;
    private final ClientHandler.Listener delegate;
    private final List<ClientHandler> handlers = new CopyOnWriteArrayList<>();
    private volatile ServerSocket serverSocket;
    private volatile boolean stopped;

    public GameServer(int port, ClientHandler.Listener delegate) {
        this.requestedPort = port;
        this.delegate = delegate;
    }

    public void start() throws IOException {
        ServerSocket ss = new ServerSocket();
        ss.setReuseAddress(true);
        ss.bind(new InetSocketAddress(requestedPort));
        serverSocket = ss;

        Thread acceptor = new Thread(this::acceptLoop, "acceptor");
        acceptor.setDaemon(true);
        acceptor.start();
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    public void broadcast(Msg msg) {
        for (ClientHandler h : handlers) {
            h.send(msg);
        }
    }

    public void stop() {
        stopped = true;
        try {
            serverSocket.close();
        } catch (IOException ignored) {
        }
        for (ClientHandler h : handlers) {
            h.close();
        }
    }

    private void acceptLoop() {
        while (!stopped) {
            Socket s;
            try {
                s = serverSocket.accept();
            } catch (IOException e) {
                break;
            }

            if (handlers.size() >= MAX_CONNECTIONS) {
                try {
                    s.close();
                } catch (IOException ignored) {
                }
                continue;
            }

            try {
                s.setTcpNoDelay(true);
            } catch (IOException ignored) {
            }

            ClientHandler h = new ClientHandler(s, this);
            handlers.add(h);
            h.start();
        }
    }

    @Override
    public void onMessage(ClientHandler from, Msg msg) {
        delegate.onMessage(from, msg);
    }

    @Override
    public void onDisconnect(ClientHandler from) {
        handlers.remove(from);
        delegate.onDisconnect(from);
    }
}