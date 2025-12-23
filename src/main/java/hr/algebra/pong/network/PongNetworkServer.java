package hr.algebra.pong.network;

import hr.algebra.pong.model.PongGameState;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Consumer;
import java.util.function.Supplier;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PongNetworkServer {

    private final int port;
    private final Consumer<MoveAction> onMoveReceived;
    private final Supplier<PongGameState> stateSupplier;

    private volatile boolean running = false;
    private ServerSocket serverSocket;
    private Thread acceptThread;

    private final Runnable onPauseToggle; //

    private ExecutorService clientPool;

    public PongNetworkServer(int port,
                             Consumer<MoveAction> onMoveReceived,
                             Runnable onPauseToggle,
                             Supplier<PongGameState> stateSupplier) {
        this.port = port;
        this.onMoveReceived = onMoveReceived;
        this.onPauseToggle = onPauseToggle;
        this.stateSupplier = stateSupplier;
    }

    public void start() {
        if (running) return;
        running = true;

        // Thread pool za socket client handling --> Threading koristeci visi level abstrakcije
        clientPool = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r);
            t.setDaemon(true);
            t.setName("pong-socket-client-" + t.getId());
            return t;
        });

        acceptThread = new Thread(this::acceptLoop, "pong-socket-accept-thread");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public void stop() {
        running = false;

        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception ignored) { }

        try {
            if (clientPool != null) clientPool.shutdownNow();
        } catch (Exception ignored) { }
    }

    private void acceptLoop() {
        try (ServerSocket ss = new ServerSocket(port)) {
            serverSocket = ss;

            while (running) {
                Socket client = ss.accept(); // blocking

                // Ovo-->> koristi thread pool (a ne Novi Thread za svaki client)
                if (clientPool != null) {
                    clientPool.execute(() -> processClient(client));
                } else {
                    // fallback (should not happen, but safe)
                    processClient(client);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void processClient(Socket socket) {
        try (Socket s = socket;
             ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream())) {

            oos.flush();//stream  flush prije stvaranja ois-a (prevenira OS deadlocks)

            try (ObjectInputStream ois = new ObjectInputStream(s.getInputStream())) {

                Object obj = ois.readObject();
                if (obj instanceof NetworkMessage msg) {

                    if (msg.getType() == NetworkRequestType.MOVE && msg.getAction() != null) {
                        onMoveReceived.accept(msg.getAction());
                    }

                    // SPACE u network mode-u -> server toggles pause/unpause
                    if (msg.getType() == NetworkRequestType.PAUSE_TOGGLE) {
                        if (onPauseToggle != null) onPauseToggle.run();
                    }

                    // STATE_REQUEST -> no-op, Samo returnamo latest snapshot
                }

                // Odgovor uvijek sadrzi zadnji snapshot
                PongGameState snapshot = stateSupplier.get();
                if (snapshot == null) snapshot = new PongGameState();
                oos.writeObject(snapshot);
                oos.flush();
            }

        } catch (Exception ignored) {
        }
    }
}
