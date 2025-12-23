package hr.algebra.pong.network;

import java.io.Serializable;

//player2 klijent šalje svoje poteze NetworkMessage objecte Serveru (player1)
//Server ih prima apply-ja ih GameENignu i onda simulira IGRU
//server zatim šalje klijentu PongGameState kojeg onda (snapshotove)
//Klijent renderira kako bi imao realnu sliku stanja igre
//KLIJENT ne simulira samo renderira GameState (pasivan je)

public class NetworkMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private NetworkRequestType type;
    private MoveAction action; // Koristi se samo kad je type == MOVE

    public NetworkMessage() { }

    public NetworkMessage(NetworkRequestType type) {
        this.type = type;
    }

    public NetworkMessage(NetworkRequestType type, MoveAction action) {
        this.type = type;
        this.action = action;
    }

    public NetworkRequestType getType() {
        return type;
    }

    public void setType(NetworkRequestType type) {
        this.type = type;
    }

    public MoveAction getAction() {
        return action;
    }

    public void setAction(MoveAction action) {
        this.action = action;
    }
}
