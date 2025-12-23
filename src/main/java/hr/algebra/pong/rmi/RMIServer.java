package hr.algebra.pong.rmi;

import hr.algebra.pong.jndi.ConfigurationKey;
import hr.algebra.pong.jndi.ConfigurationReader;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class RMIServer {

    private static final int RANDOM_PORT_HINT = 0;

    public static void main(String[] args) {
        try {
            int rmiPort = ConfigurationReader.getIntegerValueForKey(
                    ConfigurationKey.RMI_PORT
            );

            Registry registry = LocateRegistry.createRegistry(rmiPort);

            ChatRemoteService chatRemoteService = new ChatRemoteServiceImpl();

            ChatRemoteService skeleton =
                    (ChatRemoteService) UnicastRemoteObject.exportObject(
                            chatRemoteService,
                            RANDOM_PORT_HINT
                    );

            registry.rebind(ChatRemoteService.REMOTE_OBJECT_NAME, skeleton);

            System.out.println(
                    "RMI Chat Server started on port " + rmiPort +
                            " with name " + ChatRemoteService.REMOTE_OBJECT_NAME
            );

        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }
}
