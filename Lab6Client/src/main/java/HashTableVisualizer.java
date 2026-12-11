

import dto.SnapshotDto;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;


public class HashTableVisualizer {
    private final Canvas canvas;
    private static final double CELL_WIDTH = 80;
    private static final double CELL_HEIGHT = 60;
    private static final double PADDING = 10;

    public HashTableVisualizer(Canvas canvas) {
        this.canvas = canvas;
    }

    public void draw(SnapshotDto snapshot) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

        if (snapshot == null || snapshot.cells() == null || snapshot.cells().isEmpty()) {
            gc.setFill(Color.GRAY);
            gc.setFont(Font.font(14));
            gc.fillText("Нет данных для визуализации", 20, 30);
            return;
        }

        int capacity = snapshot.capacity();
        int cols = Math.min(capacity, 10);
        int rows = (capacity + cols - 1) / cols;

        for (int i = 0; i < snapshot.cells().size(); i++) {
            SnapshotDto.CellDto cell = snapshot.cells().get(i);
            int row = i / cols;
            int col = i % cols;
            double x = PADDING + col * (CELL_WIDTH + PADDING);
            double y = PADDING + row * (CELL_HEIGHT + PADDING);

            drawCell(gc, cell, x, y);
        }
    }

    private void drawCell(GraphicsContext gc, SnapshotDto.CellDto cell, double x, double y) {
        if (cell.deleted()) {
            gc.setFill(Color.LIGHTGRAY);
        } else if (cell.key() != null) {
            gc.setFill(Color.LIGHTGREEN);
        } else {
            gc.setFill(Color.WHITE);
        }

        gc.fillRect(x, y, CELL_WIDTH, CELL_HEIGHT);
        gc.setStroke(Color.BLACK);
        gc.strokeRect(x, y, CELL_WIDTH, CELL_HEIGHT);

        gc.setFill(Color.GRAY);
        gc.setFont(Font.font(10));
        gc.fillText("[" + cell.index() + "]", x + 2, y + 12);

        if (cell.key() != null) {
            gc.setFill(Color.BLACK);
            gc.setFont(Font.font(11));
            String key = cell.key().length() > 10 ? cell.key().substring(0, 10) + "..." : cell.key();
            gc.fillText("K: " + key, x + 2, y + 30);

            if (cell.value() != null) {
                String value = cell.value().length() > 10 ? cell.value().substring(0, 10) + "..." : cell.value();
                gc.fillText("V: " + value, x + 2, y + 45);
            }
        }

        if (cell.deleted()) {
            gc.setStroke(Color.RED);
            gc.setLineWidth(2);
            gc.strokeLine(x, y, x + CELL_WIDTH, y + CELL_HEIGHT);
            gc.strokeLine(x + CELL_WIDTH, y, x, y + CELL_HEIGHT);
            gc.setLineWidth(1);
        }
    }
}