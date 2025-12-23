package hr.algebra.pong.engine;

import java.util.concurrent.ThreadLocalRandom;

import hr.algebra.pong.model.PongGameState;


public class GameEngine {



 /*----------------------------Configuracija------------------------*/



    //TODO Napravi binding

    // Prebaci konstante u novi fajl ??

    // --- Dimenzije  --- //NE FINAL trebamo resizat
    private  int width;
    private  int height;

    // --- Paddle ---
    private final double paddleWidth = 12;
    private final double paddleHeight = 100;
    private final double paddleSpeed = 360;          // px/sec

    // ----- Lopta -----
    private final double ballRadius = 8;
    private final double ballSpeedStart = 240;       // px/sec  //bilo je 320
    private final double ballSpeedMax = 640;         // px/sec
    private final double ballSpeedIncrement = 18;    // on paddle hit
    private final int winScore = 11;                 // do koliko se igra


    //Prebaci u property-e aka IntergerProperty leftscore = new SimpleIntergerProperty (0)

    /*private final IntegerProperty leftScore = new SimpleIntegerProperty(0);
    private final IntegerProperty rightScore = new SimpleIntegerProperty(0);
    private final BooleanProperty paused = new SimpleBooleanProperty(false);
    private final BooleanProperty gameOver = new SimpleBooleanProperty(false);
    private final StringProperty statusMessage = new SimpleStringProperty(DEFAULT_STATUS)*/

   //Polozaj
    private double leftY, rightY;
    private double ballX, ballY, ballDX, ballDY;

    //Stanje
    private int leftScore = 0, rightScore = 0;  //Startni skor
    private boolean paused = false;
    private boolean gameOver = false;

    private boolean rightAi = false;                 // AI toggle

    // Inputi po frameu (iZ controller)
    private boolean lUp, lDown, rUp, rDown;

    public GameEngine(int width, int height) {
        this.width = width;
        this.height = height;
        resetPositions(true);
    }

    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;

        //
        int oldW = this.width;
        int oldH = this.height;

        this.width = width;
        this.height = height;

        // Ako je staro validno samo resize
        if (oldW <= 0 || oldH <= 0) {
            leftY = (height - paddleHeight) / 2.0;
            rightY = (height - paddleHeight) / 2.0;
            ballX = width / 2.0;
            ballY = height / 2.0;
            return;
        }

        // Scale
        double sx = (double) width / oldW;
        double sy = (double) height / oldH;

        leftY *= sy;
        rightY *= sy;

        ballX *= sx;
        ballY *= sy;


        leftY = clamp(leftY, 0, height - paddleHeight);
        rightY = clamp(rightY, 0, height - paddleHeight);

        ballX = clamp(ballX, ballRadius, width - ballRadius);
        ballY = clamp(ballY, ballRadius, height - ballRadius);
    }


    // Pozvano za svaki frame od kontrolera
    public void setInputs(boolean lUp, boolean lDown, boolean rUp, boolean rDown) {
        this.lUp = lUp; this.lDown = lDown; this.rUp = rUp; this.rDown = rDown;
    }

    public void update(double dt) {
        if (paused || gameOver) return;


        if (dt > 0.05) dt = 0.05;

        // --- Paddles ---
        double l = leftY + (lDown ? paddleSpeed * dt : 0) - (lUp ? paddleSpeed * dt : 0);
        double r;
        if (rightAi) {
            // "AI" prati ball Y - --- :sa ogranicenom brzinom
            double target = ballY - paddleHeight / 2.0;
            double diff = target - rightY;
            double maxMove = paddleSpeed * dt;
            double move = Math.max(-maxMove, Math.min(maxMove, diff));
            r = rightY + move;
        } else {
            r = rightY + (rDown ? paddleSpeed * dt : 0) - (rUp ? paddleSpeed * dt : 0);
        }
        leftY = clamp(l, 0, height - paddleHeight);
        rightY = clamp(r, 0, height - paddleHeight);

        // --- Loptica Movements ---
        ballX += ballDX * dt;
        ballY += ballDY * dt;

        // --- Top/bottom wall bounce ---
        if (ballY - ballRadius <= 0) {
            ballY = ballRadius;
            ballDY = -ballDY;
        }
        if (ballY + ballRadius >= height) {
            ballY = height - ballRadius;
            ballDY = -ballDY;
        }

        // --- Paddle kolizizja ---
        final double lpX = 40;
        final double rpX = width - 40 - paddleWidth;

        // Left paddle (moving left)
        if (ballDX < 0 && ballX - ballRadius <= lpX + paddleWidth && ballX - ballRadius >= lpX) {
            if (ballY >= leftY && ballY <= leftY + paddleHeight) {
                reflectFromPaddle(true);
                // nudge out to avoid sticking
                ballX = lpX + paddleWidth + ballRadius + 0.5;
            }
        }

        // Right paddle (moving right)
        if (ballDX > 0 && ballX + ballRadius >= rpX && ballX + ballRadius <= rpX + paddleWidth) {
            if (ballY >= rightY && ballY <= rightY + paddleHeight) {
                reflectFromPaddle(false);
                ballX = rpX - ballRadius - 0.5;
            }
        }

        // --- Score ---
        if (ballX < 0) {
            rightScore++;
            onPoint(false); // right scored
        } else if (ballX > width) {
            leftScore++;
            onPoint(true); // left scored
        }
    }

    private void reflectFromPaddle(boolean left) {
        double paddleCenterY = (left ? leftY : rightY) + paddleHeight / 2.0;
        double rel = (ballY - paddleCenterY) / (paddleHeight / 2.0); // -1..+1
        // limit angle to 60 degrees
        double max = Math.toRadians(60);
        double speed = Math.min(Math.hypot(ballDX, ballDY) + ballSpeedIncrement, ballSpeedMax);
        double angle = rel * max;
        double dir = left ? 1 : -1;

        ballDX = dir * speed * Math.cos(angle);
        ballDY =        speed * Math.sin(angle);
    }

    private void onPoint(boolean leftScored) {
        // Pauza nakon score-a /mora se stisnut space
        paused = true;

        // check game over
        if (leftScore >= winScore || rightScore >= winScore) {
            gameOver = true;
            return;
        }

        resetBall(leftScored);
    }

    private void resetPositions(boolean serveLeft) {
        leftY = (height - paddleHeight) / 2.0;
        rightY = (height - paddleHeight) / 2.0;
        paused = false;
        gameOver = false;
        resetBall(serveLeft);
    }

    private void resetBall(boolean serveLeft) {
        ballX = width / 2.0;
        ballY = height / 2.0;
        double angle = Math.toRadians(ThreadLocalRandom.current().nextDouble(-30, 30));
        double dir = serveLeft ? 1 : -1;
        ballDX = dir * ballSpeedStart * Math.cos(angle);
        ballDY =        ballSpeedStart * Math.sin(angle);
    }

    public void hardReset() {
        leftScore = rightScore = 0;
        gameOver = false;
        paused = false;
        resetPositions(true);
    }

    //  toggles ---
    public void pause()     { paused = true; }
    public void unpause()   { paused = false; }
    public boolean isPaused()   { return paused; }
    public boolean isGameOver() { return gameOver; }

    public void toggleRightAi() { rightAi = !rightAi; }
    public boolean isRightAi()  { return rightAi; }

    // Getteri koristeni od controller/renderer ---
    public double getLeftY()       { return leftY; }
    public double getRightY()      { return rightY; }
    public double getBallX()       { return ballX; }
    public double getBallY()       { return ballY; }
    public double getBallRadius()  { return ballRadius; }
    public double getPaddleWidth() { return paddleWidth; }
    public double getPaddleHeight(){ return paddleHeight; }
    public int getLeftScore()      { return leftScore; }
    public int getRightScore()     { return rightScore; }
    public int getWidth()          { return width; }
    public int getHeight()         { return height; }

    // Serialization HElpers

    public PongGameState toGameState() {
        return new PongGameState(
                width,
                height,
                leftY,
                rightY,
                ballX,
                ballY,
                ballDX,
                ballDY,
                leftScore,
                rightScore,
                paused,
                gameOver,
                rightAi
        );
    }

    public void fromGameState(PongGameState state) {
        if (state == null) {
            return;
        }

        // width & height su finalni u ovom engine-u (promijeni)
        //Ps.Nisu vise , width i heaight su resizable namjerno ih ne overwriteamo iz save-a
        this.leftY = state.getLeftY();
        this.rightY = state.getRightY();
        this.ballX = state.getBallX();
        this.ballY = state.getBallY();
        this.ballDX = state.getBallDX();
        this.ballDY = state.getBallDY();

        this.leftScore = state.getLeftScore();
        this.rightScore = state.getRightScore();

        this.paused = state.isPaused();
        this.gameOver = state.isGameOver();
        this.rightAi = state.isRightAi();
    }

    //GETERI ZA Property-e
   /* public IntegerProperty leftScoreProperty() { return leftScore; }
    public IntegerProperty rightScoreProperty() { return rightScore; }
    public BooleanProperty pausedProperty() { return paused; }
    public BooleanProperty gameOverProperty() { return gameOver; }
    public StringProperty statusMessageProperty() { return statusMessage; } */


    // --- Utils ---
    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
