package hr.algebra.pong.controller;

import hr.algebra.pong.GameApplication;
import hr.algebra.pong.model.PlayerType;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;

public class MenuController {

    @FXML
    public void onLocalGame(ActionEvent event) {
        GameApplication.setPlayerType(PlayerType.LOCAL_SINGLE);

        GameApplication.showGameScene();
    }

    @FXML
    public void onNetworkPlayer1(ActionEvent event) {
        GameApplication.setPlayerType(PlayerType.NETWORK_PLAYER_1);


        showInfo("Network mode", "Pokrećete igru kao Player 1 (Host).");
        GameApplication.showGameScene();
    }

    @FXML
    public void onNetworkPlayer2(ActionEvent event) {
        GameApplication.setPlayerType(PlayerType.NETWORK_PLAYER_2);

        // Za poslje : Konektaj sa  HOSTNAME:PORT_PLAYER_1 il PORT_PLAYER_2 etc.

        showInfo("Network mode", "Pokrećete igru kao Player 2 (Client).");
        GameApplication.showGameScene();
    }

    @FXML
    public void onExit(ActionEvent event) {
        javafx.application.Platform.exit();
    }

    private void showInfo(String title, String content) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}

