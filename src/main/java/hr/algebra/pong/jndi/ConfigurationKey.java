package hr.algebra.pong.jndi;

public enum ConfigurationKey {
//Povlacim vrijednosti iz Resources/app.conf -> git ignore
    PLAYER_1_SERVER_PORT("player.one.server.port"), //Posluzi kao server port (socket)
    PLAYER_2_SERVER_PORT("player.two.server.port"), //klijent
    HOSTNAME("host.name"),
    RMI_PORT("rmi.server.port");

    private final String key;

    ConfigurationKey(final String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }
}
