package hr.algebra.pong.network;

import hr.algebra.pong.model.PongGameState;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class PongNetworkClient {

    private final String host;
    private final int port;

    public PongNetworkClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public PongGameState sendMoveAndGetState(MoveAction action) throws Exception {
        NetworkMessage msg = new NetworkMessage(NetworkRequestType.MOVE, action);
        return sendAndReceive(msg);
    }

    public PongGameState requestState() throws Exception {
        NetworkMessage msg = new NetworkMessage(NetworkRequestType.STATE_REQUEST);
        return sendAndReceive(msg);
    }

    public PongGameState togglePauseAndGetState() throws Exception {
        NetworkMessage msg = new NetworkMessage(NetworkRequestType.PAUSE_TOGGLE);
        return sendAndReceive(msg);
    }

    private PongGameState sendAndReceive(NetworkMessage msg) throws Exception {
        try (Socket socket = new Socket(host, port);
             ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream())) {


            oos.flush();  //stream header flush prije stvaranja ois-a (prevenira OS deadlocks)

            try (ObjectInputStream ois = new ObjectInputStream(socket.getInputStream())) {

                oos.writeObject(msg);
                oos.flush();

                Object response = ois.readObject();
                return (PongGameState) response;
            }
        }
    }

}
