package hr.algebra.pong.utils;

import hr.algebra.pong.engine.GameEngine;
import hr.algebra.pong.model.PongGameState;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class PongGameUtils {

    // folder i file for savegame
    private static final String SAVE_FOLDER = "game";
    private static final String SAVE_FILE = "save.dat";

    public static void saveGame(GameEngine engine) throws IOException {
        if (engine == null) {
            throw new IllegalArgumentException("Engine is null");
        }

        PongGameState state = engine.toGameState();

        Path folderPath = Paths.get(SAVE_FOLDER);
        if (!Files.exists(folderPath)) {
            Files.createDirectories(folderPath);
        }

        Path savePath = folderPath.resolve(SAVE_FILE);

        try (ObjectOutputStream oos = new ObjectOutputStream(
                new BufferedOutputStream(Files.newOutputStream(savePath)))) {
            oos.writeObject(state);
        }
    }

    public static PongGameState loadGame() throws IOException, ClassNotFoundException {
        Path savePath = Paths.get(SAVE_FOLDER, SAVE_FILE);
        if (!Files.exists(savePath)) {
            throw new FileNotFoundException("Save file not found: " + savePath.toAbsolutePath());
        }

        try (ObjectInputStream ois = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(savePath)))) {
            Object obj = ois.readObject();
            if (obj instanceof PongGameState state) {
                return state;
            } else {
                throw new IOException("Unexpected object in save file: " + obj.getClass());
            }
        }
    }
}
