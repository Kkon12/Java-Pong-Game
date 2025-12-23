package hr.algebra.pong.controller;

import hr.algebra.pong.GameApplication;
import hr.algebra.pong.engine.GameEngine;
import hr.algebra.pong.engine.Renderer;
import hr.algebra.pong.jndi.ConfigurationKey;
import hr.algebra.pong.jndi.ConfigurationReader;
import hr.algebra.pong.model.PlayerType;
import hr.algebra.pong.model.PongGameState;
import hr.algebra.pong.rmi.ChatRemoteService;
import hr.algebra.pong.utils.DialogUtils;
import hr.algebra.pong.utils.DocumentationUtils;
import hr.algebra.pong.utils.PongGameUtils;

import hr.algebra.pong.network.MoveAction;
import hr.algebra.pong.network.PongNetworkClient;
import hr.algebra.pong.network.PongNetworkServer;

import hr.algebra.pong.xml.GameConfig;
import hr.algebra.pong.xml.GameConfigDomService;



import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.ResourceBundle;
import java.util.Set;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import hr.algebra.pong.concurrency.AppExecutors;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;



public class GameController implements Initializable {

    // --------- Game UI ---------
    @FXML private Canvas canvas;
    @FXML private Text scoreText;
    @FXML private Text statusText;

    // --------- Chat UI (from game.fxml) ---------

    @FXML private TextField chatInput;
    @FXML private TextArea chatArea;
//Chat toggle
    @FXML private javafx.scene.layout.VBox chatContainer;
    @FXML private javafx.scene.control.Button toggleChatBtn;
    @FXML private javafx.scene.layout.VBox chatBody;

    //resajzing
    @FXML private javafx.scene.layout.AnchorPane gamePane;



    private GraphicsContext gc;
    private final Set<KeyCode> keys = new HashSet<>();

    private GameEngine engine;
    private Renderer renderer;

    private AnimationTimer loop;
    private long lastNs;



    private static final String DEFAULT_STATUS =
            "W/S & ↑/↓ move • SPACE pause • R reset • F1 toggle AI (right)";

    // --------- Mode ---------
    private PlayerType playerType;

    // --------- RMI chat ---------
    private ChatRemoteService chatService;
    private Timeline chatRefreshTimeline;
    private Timeline chatConnectRetryTimeline; //DA Player1/2 ne starta prije Servera kod Compound RUn-a


    //Chat toggle

    private boolean chatCollapsed = false;
    //private double expandedHeight = -1;
    //private double collapsedHeight = -1;

    //  Socket networking
    private PongNetworkServer networkServer;
    private PongNetworkClient networkClient;

    private ScheduledFuture<?> statePollFuture;

    // Server-side: player2_klijent input flags
    private final AtomicBoolean remoteUp = new AtomicBoolean(false);
    private final AtomicBoolean remoteDown = new AtomicBoolean(false);

    // Server-side: zadnjisnapshot snapshot (cita od socket threads)
    private final AtomicReference<PongGameState> latestSnapshot = new AtomicReference<>(null);

    // Client-side: smanjuje lagg i thread spam
    private final AtomicBoolean pollInFlight = new AtomicBoolean(false);


    //  XML config (DOM)
    private final GameConfigDomService xmlConfigService = new GameConfigDomService();

    // Overrides loaded from XML (if null -> use ConfigurationReader)
    private String xmlHostOverride = null;
    private Integer xmlPlayerOnePortOverride = null;
    private Integer xmlPlayerTwoPortOverride = null;
    private Integer xmlRmiPortOverride = null;
    private Integer xmlPollMsOverride = null;


    //threadd executor-->
    // Networking: single thread to avoid creating a new Thread per poll (smanjuje i lagg i jitter)
    private final ExecutorService netExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "pong-net-executor");
        t.setDaemon(true);
        return t;
    });


    private String baseStatusText = DEFAULT_STATUS;



    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Mode mora odma biti znan ->selektan u Meni (menu.fxml)-->PS.irelevantno kod compound runa=?
        playerType = GameApplication.getPlayerType();

        // Init game
        gc = canvas.getGraphicsContext2D();

        // Canvas popuni AnchorPane (responsive)
        canvas.widthProperty().bind(gamePane.widthProperty());
        canvas.heightProperty().bind(gamePane.heightProperty());



        engine = new GameEngine(800, 600);
        renderer = new Renderer(800, 600);

        // Async load resources/config
        loadConfigAsync();

// Kad se mijenja canvas, update engine/renderer dimensions
        canvas.widthProperty().addListener((obs, oldV, newV) -> {
            int w = (int) Math.round(newV.doubleValue());
            int h = (int) Math.round(canvas.getHeight());
            engine.resize(w, h);
            renderer.resize(w, h);

            scoreText.setLayoutX((w / 2.0) - 55);
        });

        canvas.heightProperty().addListener((obs, oldV, newV) -> {
            int w = (int) Math.round(canvas.getWidth());
            int h = (int) Math.round(newV.doubleValue());
            engine.resize(w, h);
            renderer.resize(w, h);
            // Status pri dnu
            statusText.setLayoutY(h - 15);
        });

        //STARO
       /* engine = new GameEngine(800, 600);
        renderer = new Renderer(800, 600); */

        scoreText.setText(formatScore());
        statusText.setText(baseStatusText);

        // statusText.setText(DEFAULT_STATUS);

        canvas.setFocusTraversable(true);
        Platform.runLater(() -> canvas.requestFocus());
        canvas.setOnMouseClicked(e -> canvas.requestFocus());
        ///////////////////
        ///////////////////
// Catch key events on the whole Scene (da mi chat focus nebude prioritiziran nad komandama / strelicama)
        gamePane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) return;

            newScene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                // If chat is focused, we still want W/S and arrows to control paddles -> consume these keys so TextField doesn't hijack them
                if (isGameControlKey(e.getCode())) {
                    onKeyPressed(e);
                    e.consume();
                }
            });

            newScene.addEventFilter(KeyEvent.KEY_RELEASED, e -> {
                // iako je chat fokusiran i dalje želimo da komande za upravljanje paddla radi
                if (isGameControlKey(e.getCode())) {
                    onKeyReleased(e);
                    e.consume();
                }
            });
        });
////////////


        // Init chat (Vidljivo samo kod network moda)
        initRmiChat();
        initSocketNetworking();

        // Start loop
        loop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastNs == 0) {
                    lastNs = now;
                    return;
                }
                double dt = (now - lastNs) / 1_000_000_000.0;
                lastNs = now;

                boolean lUp = keys.contains(KeyCode.W);
                boolean lDown = keys.contains(KeyCode.S);

                if (playerType == PlayerType.NETWORK_PLAYER_1) {
                    // SERVER: "simulira" game; right paddle input dolazi iz remoteFlagova
                    boolean rUp = remoteUp.get();
                    boolean rDown = remoteDown.get();

                    engine.setInputs(lUp, lDown, rUp, rDown);
                    engine.update(dt);

                    //snapshot kojeg koriste socket threadove za odgovor clientu (player2)
                    latestSnapshot.set(engine.toGameState());


                } else if (playerType == PlayerType.NETWORK_PLAYER_2) {
                    // CLIENT: NE utice na fiziku lokalno (prevents desync).
                    // Engine se updated-a preko received PongGameState od/iz requestStateInBackground/sendMoveInBackground.

                } else {
                    // LOCAL mode: postojec behaviour
                    boolean rUp = keys.contains(KeyCode.UP);
                    boolean rDown = keys.contains(KeyCode.DOWN);

                    engine.setInputs(lUp, lDown, rUp, rDown);
                    engine.update(dt);
                }

                scoreText.setText(formatScore());

                if (engine.isGameOver()) {
                    statusText.setText("Game over — R to reset!");
                } else if (engine.isPaused()) {
                    statusText.setText("Paused — SPACE to resume, R reset");
                } else {
                    statusText.setText(baseStatusText);
                    //statusText.setText(DEFAULT_STATUS); STARO
                }

                renderer.render(gc, engine);
            }
        };
        loop.start();
    }

    private String formatScore() {
        return String.format("%02d : %02d", engine.getLeftScore(), engine.getRightScore());
    }

    private boolean isGameControlKey(KeyCode code) {
        return code == KeyCode.W ||
                code == KeyCode.S ||
                code == KeyCode.UP ||
                code == KeyCode.DOWN ||
                code == KeyCode.SPACE ||
                code == KeyCode.R ||
                code == KeyCode.F1;
    }


    // -----RMI CHAT
    //inicijalno radi normalno pokreni instansu RMIserver , pa ,PLayer 1 i 2 -> Chat Radi OK
    //ali opcija dva da sve run-a u jednom kliku automatski / Compound run (Pong (sve)) ,
    // -> Problem : uvijek run-a Playera prije servera,
    //dolazi do exceptiona :-> "Chat unavailable. Start RMIServer first." i stop
    //Riješenje Novi InnitRmiChat() + Helper meth TryConnectChat()::->
    //ako je konektan -> OK
    //Ako ne -> Neka Retry-a svakih 500ms sve dok ne uspije -> TryConnectChat()
    //kad uspije startaj refresh timeline
    //zaustavlja Timeline kod exita -> OnExit() -> chatRefreshTimeline.stop()/ChatConnectTimeline.stop()


   private void initRmiChat() {
        boolean isNetwork =
                playerType == PlayerType.NETWORK_PLAYER_1 ||
                        playerType == PlayerType.NETWORK_PLAYER_2;

        // Hide chat in local mode
       if (chatContainer != null) {
           chatContainer.setVisible(isNetwork);
           chatContainer.setManaged(isNetwork);
       }

       if (!isNetwork) return;

// Po defaultu Chat je expande-an(samo u networkmodu)
       chatCollapsed = false;
       if (chatBody != null) {
           chatBody.setVisible(true);
           chatBody.setManaged(true);
       }
       if (toggleChatBtn != null) toggleChatBtn.setText("Hide chat");

       // Show immediate status
        if (chatArea != null) {
            chatArea.setText("Connecting to chat...\n");
        }

       // Probaj odma,nastavi probavati dok ne uspije
        tryConnectChat();
       //TimeLine je schedulere  koji executa kod nakon vremena ,,ovdje nkn 500ms ,lambda->
       //->Execute->Ection event tryConnectChat()
        chatConnectRetryTimeline = new Timeline(
                new KeyFrame(Duration.millis(500), e -> tryConnectChat())
        );
        chatConnectRetryTimeline.setCycleCount(Timeline.INDEFINITE); //ponavljanje dok ga ne zaustavim stop()
        chatConnectRetryTimeline.play();
    }

    private void initSocketNetworking() {
        boolean isNetwork =
                playerType == PlayerType.NETWORK_PLAYER_1 ||
                        playerType == PlayerType.NETWORK_PLAYER_2;

        if (!isNetwork) return;

    /* staro prije XML DOM
    String host = ConfigurationReader.getStringValueForKey(ConfigurationKey.HOSTNAME);
    int port = ConfigurationReader.getIntegerValueForKey(ConfigurationKey.PLAYER_1_SERVER_PORT); //ser_sock */

        //koristi xmloverride ako nije null ako je null idi starim putem preko ConfigrationKey-a odnosno Confreadera
        String host = (xmlHostOverride != null)
                ? xmlHostOverride
                : ConfigurationReader.getStringValueForKey(ConfigurationKey.HOSTNAME);

        int port = (xmlPlayerOnePortOverride != null)
                ? xmlPlayerOnePortOverride
                : ConfigurationReader.getIntegerValueForKey(ConfigurationKey.PLAYER_1_SERVER_PORT); //ser_sock

        if (playerType == PlayerType.NETWORK_PLAYER_1) {
            // SERVER / HOST

            // AtomicReference -> set initial snapshot
            latestSnapshot.set(engine.toGameState());

            networkServer = new PongNetworkServer(
                    port,
                    this::applyRemoteMoveAction,

                    // SPACE pause/unpause is authoritative on server (Server side pauzira i unpauzira (jer client samo lokalno sebI)
                    () -> {
                        if (engine.isGameOver()) return;
                        if (engine.isPaused()) engine.unpause();
                        else engine.pause();
                    },

                    // Supplier MUST return PongGameState, not AtomicReference
                    () -> {
                        PongGameState snap = latestSnapshot.get();
                        return (snap != null) ? snap : new PongGameState();
                    }
            );

            networkServer.start();

            if (statusText != null) { //SERVER
        /* baseStatusText = "Server started on port " + port + " (waiting for client)...";
         statusText.setText(DEFAULT_STATUS);*/ //2v

                baseStatusText = "Server started on port " + port + " (waiting for client)...";
                statusText.setText(baseStatusText);

                //statusText.setText("Server started on port " + port + " (waiting for client)...");
            }

        } else {
            // CLIENT
            networkClient = new PongNetworkClient(host, port);

            // poll ms from XML (or default)
            int pollMs = (xmlPollMsOverride != null) ? xmlPollMsOverride : 16;

            // IMPORTANT: use ScheduledExecutor polling (threaded, stable), not Timeline
            startClientPolling(pollMs);

            if (statusText != null) {
                baseStatusText = "Client connected to " + host + ":" + port;
                statusText.setText(baseStatusText);

        /*  baseStatusText = "Client connected to " + host + ":" + port;
            statusText.setText(DEFAULT_STATUS); */ //v2
                //statusText.setText("Client connected to " + host + ":" + port);
            }
        }
    }

    private void applyRemoteMoveAction(MoveAction action) {
        if (action == null) return;

        switch (action) {
            case UP_PRESS -> remoteUp.set(true);
            case UP_RELEASE -> remoteUp.set(false);
            case DOWN_PRESS -> remoteDown.set(true);
            case DOWN_RELEASE -> remoteDown.set(false);

        }
    }

   /* private void requestStateInBackground() { //Zamijenjeno sa startClientPolling()
        if (networkClient == null) return;
        netExecutor.execute(() -> {
            try {
                PongGameState state = networkClient.requestState();
                if (state == null) return;

                Platform.runLater(() -> {
                    // Client does NOT simulate physics; it just renders authoritative snapshots
                    engine.fromGameState(state);
                });
            } catch (Exception ignored) {
                // Keep trying (server may not be ready yet, temporary disconnect, etc.)
            }
        });
    }*/

    private void sendMoveInBackground(MoveAction action) {
        if (networkClient == null) return;

        netExecutor.execute(() -> {
            try {
                // Send move, server replies with newest snapshot (we can apply immediately)
                PongGameState state = networkClient.sendMoveAndGetState(action);
                if (state == null) return;

                Platform.runLater(() -> engine.fromGameState(state));
            } catch (Exception ignored) {
            }
        });
    }





    private void tryConnectChat() {
        if (chatService != null) return; // already connected

        try {
            //String host = ConfigurationReader.getStringValueForKey(ConfigurationKey.HOSTNAME);
           // int port = ConfigurationReader.getIntegerValueForKey(ConfigurationKey.RMI_PORT);

           // ako nije null ide xmlhostOverride ako je ConfKey i dohvacaj RMI_port i hostname Starim putem
            String host = (xmlHostOverride != null)
                    ? xmlHostOverride
                    : ConfigurationReader.getStringValueForKey(ConfigurationKey.HOSTNAME);

            int port = (xmlRmiPortOverride != null)
                    ? xmlRmiPortOverride
                    : ConfigurationReader.getIntegerValueForKey(ConfigurationKey.RMI_PORT);


            Registry registry = LocateRegistry.getRegistry(host, port);
            chatService = (ChatRemoteService) registry.lookup(ChatRemoteService.REMOTE_OBJECT_NAME);

            // Stop retry loop
            if (chatConnectRetryTimeline != null) {
                chatConnectRetryTimeline.stop();
            }

            // Start refresh loop //kad je konektan
            //svakih 500ms refresha TextArea i dobbavlja poruke
            chatRefreshTimeline = new Timeline(
                    new KeyFrame(Duration.millis(500), e -> refreshChat())
            );
            chatRefreshTimeline.setCycleCount(Timeline.INDEFINITE);
            chatRefreshTimeline.play();

            if (chatArea != null) {
                chatArea.appendText("Connected to chat (" + host + ":" + port + ").\n");
            }

            refreshChat();
        } catch (Exception ex) {

            if (chatArea != null && !chatArea.getText().startsWith("Connecting")) {
                chatArea.setText("Connecting to chat...\n");
            }
        }
    }



    private void refreshChat() {
        if (chatService == null || chatArea == null) return;

        try {
            var messages = chatService.getAllMessages();

            // Build teksta>-> lokalno
            StringBuilder sb = new StringBuilder();
            for (String msg : new ArrayList<>(messages)) {
                sb.append(msg).append("\n");
            }

            chatArea.setText(sb.toString());
            chatArea.positionCaret(chatArea.getLength());
        } catch (Exception ignored) {
            // Stopiraj()chatRefreshTImeline ako nesto krene krivo?
             //if (chatRefreshTimeline != null) chatRefreshTimeline.stop();
        }
    }

    // FXML target: onAction="#onSendChatMessage" ---> Chat ARea
    @FXML
    public void onSendChatMessage(ActionEvent event) {
        if (chatService == null || chatInput == null) return;

        String text = chatInput.getText();
        if (text == null || text.isBlank()) return;

        try {
            String sender = (playerType == PlayerType.NETWORK_PLAYER_1) ? "PLAYER_1" : "PLAYER_2";
            chatService.sendChatMessage(sender + ": " + text.trim());

            chatInput.clear();
            refreshChat();
        } catch (Exception ex) {
            DialogUtils.showError("Chat", "Failed to send: " + ex.getMessage());
        }
    }

    //  INPUT -> Reset,R, i kao AI (stavi F1 (Fn+F1))

    @FXML
    private void onKeyPressed(KeyEvent e) {

        // SERVER: ignoriraj lokalne komande arrow keys (jer right paddle je remote-controlled)
        // CLIENT: ignoriraj lokalne komande  W/S (jer left paddle je server-controlled)
        if (playerType == PlayerType.NETWORK_PLAYER_1 &&
                (e.getCode() == KeyCode.UP || e.getCode() == KeyCode.DOWN)) {
            return;
        }
        if (playerType == PlayerType.NETWORK_PLAYER_2 &&
                (e.getCode() == KeyCode.W || e.getCode() == KeyCode.S)) {
            return;
        }

        // Debounce: sprijeci key-repeat (posebno SPACE) da ne okida vise puta dok drzis tipku
        if (!keys.add(e.getCode())) {
            return;
        }

        // NETWORK CLIENT (PLAYER 2): shalje arrow press events kao "pokrete/moves" preko TCP
        if (playerType == PlayerType.NETWORK_PLAYER_2) {
            if (e.getCode() == KeyCode.UP) {
                sendMoveInBackground(MoveAction.UP_PRESS);
            } else if (e.getCode() == KeyCode.DOWN) {
                sendMoveInBackground(MoveAction.DOWN_PRESS);
            }
        }

        switch (e.getCode()) {
            case SPACE -> {
                if (engine.isGameOver()) return;

                // CLIENT must ask SERVER to pause/unpause
                if (playerType == PlayerType.NETWORK_PLAYER_2) {
                    sendPauseToggleInBackground();
                    return;
                }

                // SERVER  can toggle directly
                if (engine.isPaused()) engine.unpause();
                else engine.pause();
            }
            case R -> engine.hardReset();
            case F1 -> {
                engine.toggleRightAi();
                statusText.setText(engine.isRightAi() ? "AI ON (right paddle)" : "AI OFF (right)");
            }
            default -> { }
        }
    }


    @FXML
    private void onKeyReleased(KeyEvent e) {

        // SERVER: ignoriraj lokalne komande  -> arrow keys (jer right paddle je remote-controlled)
        // CLIENT: ignoriraj lokalne komande---> W/S (jer left paddle je server-controlled)
        if (playerType == PlayerType.NETWORK_PLAYER_1 &&
                (e.getCode() == KeyCode.UP || e.getCode() == KeyCode.DOWN)) {
            return;
        }
        if (playerType == PlayerType.NETWORK_PLAYER_2 &&
                (e.getCode() == KeyCode.W || e.getCode() == KeyCode.S)) {
            return;
        }

        keys.remove(e.getCode());

        // NETWORK CLIENT (PLAYER 2): salje arrow release evente kao "moves" preko TCP
        if (playerType == PlayerType.NETWORK_PLAYER_2) {
            if (e.getCode() == KeyCode.UP) {
                sendMoveInBackground(MoveAction.UP_RELEASE);
            } else if (e.getCode() == KeyCode.DOWN) {
                sendMoveInBackground(MoveAction.DOWN_RELEASE);
            }
        }
    }


    //  Meni alatna traka opcije funkcije

    public void onGenerateDocumentation(ActionEvent event) {
        boolean confirmed = DialogUtils.showConfirmation(
                "Dokumentacija",
                "Jeste li sigurni da želite generirati dokumentaciju?"
        );

        if (!confirmed) return;

        try {
            DocumentationUtils.generateHtmlDocumentationFile();
            DialogUtils.showInfo("Dokumentacija",
                    "Dokumentacija je uspješno generirana u folderu 'doc/documentation.html'.");
        } catch (IOException e) {
            DialogUtils.showError("Greška",
                    "Došlo je do greške pri generiranju dokumentacije: " + e.getMessage());
        }
    }

    public void onNewGame(ActionEvent event) {
        if (engine != null) {
            engine.hardReset();
            statusText.setText("Nova igra započeta.");
        }
    }

    public void onSaveGame(ActionEvent event) {
        if (engine == null) {
            DialogUtils.showError("Spremanje igre", "Igra još nije pokrenuta.");
            return;
        }

        try {
            PongGameUtils.saveGame(engine);
            DialogUtils.showInfo("Spremanje igre", "Igra je uspješno spremljena u 'game/save.dat'.");
        } catch (IOException e) {
            DialogUtils.showError("Greška", "Greška pri spremanju igre: " + e.getMessage());
        }
    }

    public void onLoadGame(ActionEvent event) {
        if (engine == null) {
            DialogUtils.showError("Učitavanje igre", "Igra još nije pokrenuta.");
            return;
        }

        try {
            PongGameState state = PongGameUtils.loadGame();
            engine.fromGameState(state);
            statusText.setText("Igra učitana.");
        } catch (IOException | ClassNotFoundException e) {
            DialogUtils.showError("Greška", "Greška pri učitavanju igre: " + e.getMessage());
        }
    }

    @FXML
    public void onToggleChat(ActionEvent event) {
        chatCollapsed = !chatCollapsed;

        if (chatBody != null) {
            chatBody.setVisible(!chatCollapsed);
            chatBody.setManaged(!chatCollapsed);
        }

        if (toggleChatBtn != null) {
            toggleChatBtn.setText(chatCollapsed ? "Show chat" : "Hide chat");
        }

        Platform.runLater(() -> canvas.requestFocus());
    }

    private void sendPauseToggleInBackground() {
        if (networkClient == null) return;

        netExecutor.execute(() -> {
            try {
                PongGameState state = networkClient.togglePauseAndGetState();
                if (state == null) return;

                Platform.runLater(() -> engine.fromGameState(state));
            } catch (Exception ignored) {
            }
        });
    }

    public void onSaveXmlConfig(ActionEvent event) {
        try {

            String host = (xmlHostOverride != null)
                    ? xmlHostOverride
                    : ConfigurationReader.getStringValueForKey(ConfigurationKey.HOSTNAME);

            int p1 = (xmlPlayerOnePortOverride != null)
                    ? xmlPlayerOnePortOverride
                    : ConfigurationReader.getIntegerValueForKey(ConfigurationKey.PLAYER_1_SERVER_PORT);

            int p2 = (xmlPlayerTwoPortOverride != null)
                    ? xmlPlayerTwoPortOverride
                    : ConfigurationReader.getIntegerValueForKey(ConfigurationKey.PLAYER_2_SERVER_PORT);

            int rmi = (xmlRmiPortOverride != null)
                    ? xmlRmiPortOverride
                    : ConfigurationReader.getIntegerValueForKey(ConfigurationKey.RMI_PORT);

            int pollMs = (xmlPollMsOverride != null) ? xmlPollMsOverride : 16;

            GameConfig cfg = new GameConfig(host, p1, p2, rmi, pollMs);
            xmlConfigService.save(cfg);

            DialogUtils.showInfo(
                    "XML Config",
                    "Configuration saved to:\n" + xmlConfigService.getConfigFile().getAbsolutePath()
            );
        } catch (Exception ex) {
            DialogUtils.showError("XML Config", "Failed to save XML config: " + ex.getMessage());
        }
    }

    public void onLoadXmlConfig(ActionEvent event) {
        try {
            GameConfig cfg = xmlConfigService.load();

            // Primijeni Override(ove) in-memory
            xmlHostOverride = cfg.getHostName();
            xmlPlayerOnePortOverride = cfg.getPlayerOneServerPort();
            xmlPlayerTwoPortOverride = cfg.getPlayerTwoServerPort();
            xmlRmiPortOverride = cfg.getRmiPort();
            xmlPollMsOverride = cfg.getNetworkPollMs();


            //Restart Networking i CHAt da bi promijene bile primjenjene odma ("dynamic")
            restartNetworkAndChat();

            DialogUtils.showInfo(
                    "XML Config",
                    "Configuration loaded and applied from:\n" + xmlConfigService.getConfigFile().getAbsolutePath()
            );
        } catch (Exception ex) {
            DialogUtils.showError("XML Config", "Failed to load XML config: " + ex.getMessage());
        }
    }

    private void restartNetworkAndChat() {
        // Stop trenutne chat timer-e
        if (chatRefreshTimeline != null) chatRefreshTimeline.stop();
        if (chatConnectRetryTimeline != null) chatConnectRetryTimeline.stop();
        chatService = null;

        // Stop trenutni networking
        if (statePollFuture != null) statePollFuture.cancel(true);
        statePollFuture = null;

        if (networkServer != null) networkServer.stop();
        networkServer = null;

        networkClient = null;

        // Reset remote flags/snapshot (clean state)
        remoteUp.set(false);
        remoteDown.set(false);
        latestSnapshot.set(null);

        // Re-init with new overrides
        initRmiChat();
        initSocketNetworking();
    }


    private void loadConfigAsync() {
        javafx.concurrent.Task<Void> task = new javafx.concurrent.Task<>() {
            @Override
            protected Void call() {
                try {
                    // Asinkrono ucitaj XML config (ako postoji)
                    GameConfig cfg = xmlConfigService.load();

                    xmlHostOverride = cfg.getHostName();
                    xmlPlayerOnePortOverride = cfg.getPlayerOneServerPort();
                    xmlPlayerTwoPortOverride = cfg.getPlayerTwoServerPort();
                    xmlRmiPortOverride = cfg.getRmiPort();
                    xmlPollMsOverride = cfg.getNetworkPollMs();

                } catch (Exception ignored) {
                    // Ako file ne postoji ili je pokvaren -> ignoriraj i koristi app.conf
                }
                return null;
            }

        };


        task.setOnSucceeded(e -> {
            if (playerType == PlayerType.NETWORK_PLAYER_1 || playerType == PlayerType.NETWORK_PLAYER_2) {
                restartNetworkAndChat();
            }
        });


        AppExecutors.io().execute(task);
    }


    private void startClientPolling(int pollMs) {
        if (statePollFuture != null && !statePollFuture.isCancelled()) {
            statePollFuture.cancel(true);
        }

        statePollFuture = AppExecutors.scheduler().scheduleAtFixedRate(() -> {
            // Preventa overalapping polls (vazno za jitter/threading stability)
            if (!pollInFlight.compareAndSet(false, true)) return;

            try {
                PongGameState state = networkClient.requestState();
                if (state == null) return;

                Platform.runLater(() -> engine.fromGameState(state));
            } catch (Exception ignored) {
                //nastavi pokusavati
            } finally {
                pollInFlight.set(false);
            }
        }, 0, pollMs, TimeUnit.MILLISECONDS);
    }



    public void onExit(ActionEvent event) {
        //Za cekanje kod Coumpund RUn
        if (chatRefreshTimeline != null) chatRefreshTimeline.stop();
        if (chatConnectRetryTimeline != null) chatConnectRetryTimeline.stop();

        //Stanje za tcp networkd
        if (statePollFuture != null) statePollFuture.cancel(true);
        if (networkServer != null) networkServer.stop();

        // Pogasi shared executors-e
        AppExecutors.shutdown();

        try {
            netExecutor.shutdownNow();
        } catch (Exception ignored) { }

        Platform.exit();


    }



}
