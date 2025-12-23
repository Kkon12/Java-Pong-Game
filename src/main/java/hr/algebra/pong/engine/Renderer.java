package hr.algebra.pong.engine;


import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;


public class Renderer {
    private int width;
    private int height;

    public Renderer(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
    }


    public void render(GraphicsContext g, GameEngine e) {
// pozadina
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, width, height);


// centar linija
        g.setStroke(Color.color(1,1,1,0.35));
        g.setLineWidth(2);
        for (int y = 10; y < height; y += 20) {
            g.strokeLine(width/2.0, y, width/2.0, y+10);
        }


// paddles
        g.setFill(Color.WHITE);
        double lpX = 40;
        double rpX = width - 40 - e.getPaddleWidth();
        g.fillRect(lpX, e.getLeftY(), e.getPaddleWidth(), e.getPaddleHeight());
        g.fillRect(rpX, e.getRightY(), e.getPaddleWidth(), e.getPaddleHeight());


// lopta
        g.fillOval(e.getBallX() - e.getBallRadius(), e.getBallY() - e.getBallRadius(), e.getBallRadius()*2, e.getBallRadius()*2);
    }
}

