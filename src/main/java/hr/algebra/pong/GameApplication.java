package hr.algebra.pong;

import hr.algebra.pong.model.PlayerType;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class GameApplication extends Application {

    public static final int WIDTH = 800;
    public static final int MENU_HEIGHT = 600;

    //Drugi Height Za chat (jer se na 800x600 nevidi) > za network mode
    public static final int GAME_HEIGHT = 800; // 780 pocetno
    //Onda ide MENU_HEIGHT u ShowMenuScene() ,a GAME_HEIGHT uu ShowGameScene()
    private static Stage mainStage;

    // selected mode
    private static PlayerType playerType = PlayerType.LOCAL_SINGLE;

    @Override
    public void start(Stage stage) throws Exception {
        mainStage = stage;
        mainStage.setTitle("Pong Game");

        if (playerType == PlayerType.NETWORK_PLAYER_1 || playerType == PlayerType.NETWORK_PLAYER_2) {
            showGameScene();
        } else {
            showMenuScene();
        }


        // showMenuScene();   // start in menu.fxml //staro

        mainStage.setResizable(true);
        mainStage.show();
    }

    public static void setPlayerType(PlayerType type) {
        playerType = type;
    }

    public static PlayerType getPlayerType() {
        return playerType;
    }

    public static void showMenuScene() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    GameApplication.class.getResource("/hr/algebra/pong/menu.fxml"));
            Scene scene = new Scene(loader.load(), WIDTH, MENU_HEIGHT);
            mainStage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
            // mogao
        }
    }

    public static void showGameScene() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    GameApplication.class.getResource("/hr/algebra/pong/game.fxml"));
            Scene scene = new Scene(loader.load(), WIDTH, GAME_HEIGHT);
            mainStage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {

        //Za selectanje preko argumenata(u edit config) za compound run //Local --local arg nisam podesio!DODO
        //post scriptum: local je default pa svejedno
        // Nprr:::
        //   --p1  => NETWORK_PLAYER_1
        //   --p2  => NETWORK_PLAYER_2
        //   --local => LOCAL_SINGLE
        if (args != null) {
            for (String a : args) {
                if ("--p1".equalsIgnoreCase(a)) {
                    setPlayerType(PlayerType.NETWORK_PLAYER_1);
                } else if ("--p2".equalsIgnoreCase(a)) {
                    setPlayerType(PlayerType.NETWORK_PLAYER_2);
                } else if ("--local".equalsIgnoreCase(a)) {
                    setPlayerType(PlayerType.LOCAL_SINGLE);
                }
            }
        }

        launch(args);
    }
}
