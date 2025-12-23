package hr.algebra.pong.model;

import java.io.Serializable;

public class PongGameState implements Serializable {

    private static final long serialVersionUID = 1L; //nepotrebno ali da se zna versioning

    private int width;
    private int height;

    private double leftY;
    private double rightY;
    private double ballX;
    private double ballY;
    private double ballDX;
    private double ballDY;

    private int leftScore;
    private int rightScore;

    private boolean paused;
    private boolean gameOver;
    private boolean rightAi;

    public PongGameState() {
    }

    public PongGameState(int width, int height,
                         double leftY, double rightY,
                         double ballX, double ballY,
                         double ballDX, double ballDY,
                         int leftScore, int rightScore,
                         boolean paused, boolean gameOver, boolean rightAi) {
        this.width = width;
        this.height = height;
        this.leftY = leftY;
        this.rightY = rightY;
        this.ballX = ballX;
        this.ballY = ballY;
        this.ballDX = ballDX;
        this.ballDY = ballDY;
        this.leftScore = leftScore;
        this.rightScore = rightScore;
        this.paused = paused;
        this.gameOver = gameOver;
        this.rightAi = rightAi;
    }

    // --- getters & setters ---

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public double getLeftY() {
        return leftY;
    }

    public void setLeftY(double leftY) {
        this.leftY = leftY;
    }

    public double getRightY() {
        return rightY;
    }

    public void setRightY(double rightY) {
        this.rightY = rightY;
    }

    public double getBallX() {
        return ballX;
    }

    public void setBallX(double ballX) {
        this.ballX = ballX;
    }

    public double getBallY() {
        return ballY;
    }

    public void setBallY(double ballY) {
        this.ballY = ballY;
    }

    public double getBallDX() {
        return ballDX;
    }

    public void setBallDX(double ballDX) {
        this.ballDX = ballDX;
    }

    public double getBallDY() {
        return ballDY;
    }

    public void setBallDY(double ballDY) {
        this.ballDY = ballDY;
    }

    public int getLeftScore() {
        return leftScore;
    }

    public void setLeftScore(int leftScore) {
        this.leftScore = leftScore;
    }

    public int getRightScore() {
        return rightScore;
    }

    public void setRightScore(int rightScore) {
        this.rightScore = rightScore;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    public boolean isRightAi() {
        return rightAi;
    }

    public void setRightAi(boolean rightAi) {
        this.rightAi = rightAi;
    }
}
