package hr.algebra.pong.xml;

public class GameConfig {

    private String hostName;
    private int playerOneServerPort;
    private int playerTwoServerPort;
    private int rmiPort;
    private int networkPollMs;

    public GameConfig() { }

    public GameConfig(String hostName, int playerOneServerPort, int playerTwoServerPort, int rmiPort, int networkPollMs) {
        this.hostName = hostName;
        this.playerOneServerPort = playerOneServerPort;
        this.playerTwoServerPort = playerTwoServerPort;
        this.rmiPort = rmiPort;
        this.networkPollMs = networkPollMs;
    }

    public String getHostName() {
        return hostName;
    }

    public void setHostName(String hostName) {
        this.hostName = hostName;
    }

    public int getPlayerOneServerPort() {
        return playerOneServerPort;
    }

    public void setPlayerOneServerPort(int playerOneServerPort) {
        this.playerOneServerPort = playerOneServerPort;
    }

    public int getPlayerTwoServerPort() {
        return playerTwoServerPort;
    }

    public void setPlayerTwoServerPort(int playerTwoServerPort) {
        this.playerTwoServerPort = playerTwoServerPort;
    }

    public int getRmiPort() {
        return rmiPort;
    }

    public void setRmiPort(int rmiPort) {
        this.rmiPort = rmiPort;
    }

    public int getNetworkPollMs() {
        return networkPollMs;
    }

    public void setNetworkPollMs(int networkPollMs) {
        this.networkPollMs = networkPollMs;
    }
}
