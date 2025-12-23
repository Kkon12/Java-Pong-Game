package hr.algebra.pong.network;

import java.io.Serializable;

public enum NetworkRequestType implements Serializable {

    MOVE,
    STATE_REQUEST,
    PAUSE_TOGGLE // <-- Novo (SPACE key in network mode jer Server mora pauzu ako je klijent stisne samo sebe pauzira)
}
