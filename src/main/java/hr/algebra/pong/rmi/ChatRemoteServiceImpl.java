package hr.algebra.pong.rmi;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChatRemoteServiceImpl implements ChatRemoteService {

    private final List<String> chatMessages =
            Collections.synchronizedList(new ArrayList<>());

    public ChatRemoteServiceImpl() {
        // no re-initialization here
    }

    @Override
    public void sendChatMessage(String message) throws RemoteException {
        chatMessages.add(message);
    }

    @Override
    public List<String> getAllMessages() throws RemoteException {
        synchronized (chatMessages) {
            return new ArrayList<>(chatMessages);
        }
    }
}
