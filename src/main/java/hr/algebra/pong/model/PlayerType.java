package hr.algebra.pong.model;

public enum PlayerType {
    LOCAL_SINGLE,      // single/local game (AI or local 2-player)
    NETWORK_PLAYER_1,  // remote player 1 (host)
    NETWORK_PLAYER_2   // remote player 2 (client)
}
