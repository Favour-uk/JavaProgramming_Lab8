package org.favour.client.components;

import javafx.collections.ObservableList;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import org.favour.model.MusicBand;

import java.util.Map;
import java.util.function.Consumer;     // ADDED
import java.util.function.BiConsumer;   // ADDED

public class MusicBandVisualizer {

    private Canvas canvas;
    private GraphicsContext gc;
    private ObservableList<MusicBand> bands;
    private Map<String, Color> userColors;
    private static final double SCALE_FACTOR = 0.5;
    private MusicBand highlightedBand = null;

    private Consumer<MusicBand> bandClickedHandler;
    private BiConsumer<MusicBand, MouseEvent> bandDoubleClickedHandler; // ADDED

    public MusicBandVisualizer(Canvas canvas) {
        this.canvas = canvas;
        this.gc = canvas.getGraphicsContext2D();

        this.canvas.widthProperty().addListener(obs -> redraw());
        this.canvas.heightProperty().addListener(obs -> redraw());

        this.canvas.setOnMouseClicked(this::handleMouseClicked);
        this.canvas.setOnMouseMoved(this::handleMouseMoved);
    }

    public void setOnBandClicked(Consumer<MusicBand> handler) {
        this.bandClickedHandler = handler;
    }

    // **UPDATED: New method to set double-click handler**
    public void setOnBandDoubleClicked(BiConsumer<MusicBand, MouseEvent> handler) {
        this.bandDoubleClickedHandler = handler;
    }

    private void handleMouseClicked(MouseEvent event) {
        MusicBand band = getBandAt(event.getX(), event.getY());

        if (event.getButton() == MouseButton.PRIMARY) {
            if (event.getClickCount() == 1) { // Single click
                if (bandClickedHandler != null) {
                    bandClickedHandler.accept(band);
                }
            } else if (event.getClickCount() == 2) { // Double click
                if (bandDoubleClickedHandler != null) {
                    bandDoubleClickedHandler.accept(band, event);
                }
            }
        }
    }


    public void drawMusicBands(ObservableList<MusicBand> bands, Map<String, Color> userColors) {
        this.bands = bands;
        this.userColors = userColors;
        redraw();
    }

    private void redraw() {
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        drawGrid();

        if (bands != null) {
            for (MusicBand band : bands) {
                drawBand(band);
            }
        }
    }

    private void drawGrid() {
        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineWidth(0.5);

        double centerX = canvas.getWidth() / 2;
        double centerY = canvas.getHeight() / 2;

        // X-axis
        gc.strokeLine(0, centerY, canvas.getWidth(), centerY);
        // Y-axis
        gc.strokeLine(centerX, 0, centerX, canvas.getHeight());

        // Draw grid lines
        double gridSize = 50;
        // Vertical lines (parallel to Y-axis)
        for (double x = centerX; x < canvas.getWidth(); x += gridSize) { gc.strokeLine(x, 0, x, canvas.getHeight()); }
        for (double x = centerX; x > 0; x -= gridSize) { gc.strokeLine(x, 0, x, canvas.getHeight()); }
        // Horizontal lines (parallel to X-axis)
        for (double y = centerY; y < canvas.getHeight(); y += gridSize) { gc.strokeLine(0, y, canvas.getWidth(), y); }
        for (double y = centerY; y > 0; y -= gridSize) { gc.strokeLine(0, y, canvas.getWidth(), y); }
    }


    private void drawBand(MusicBand band) {
        if (band.getCoordinates() == null) {
            System.err.println("MusicBand " + band.getName() + " has null coordinates, skipping visualization.");
            return;
        }

        double bandX = canvas.getWidth() / 2 + band.getCoordinates().getX() * SCALE_FACTOR;
        double bandY = canvas.getHeight() / 2 - band.getCoordinates().getY() * SCALE_FACTOR;

        double size = Math.max(10, band.getNumberOfParticipants() * 0.8);

        Color ownerColor = userColors.getOrDefault(band.getOwner(), Color.GRAY);
        gc.setFill(ownerColor.deriveColor(1, 1, 1, 0.7));
        gc.setStroke(ownerColor);
        gc.setLineWidth(2);

        gc.fillOval(bandX - size / 2, bandY - size / 2, size, size);
        gc.strokeOval(bandX - size / 2, bandY - size / 2, size, size);

        gc.setFill(Color.WHITE);
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(0.5);
        String text = String.valueOf(band.getId());
        gc.fillText(text, bandX - (gc.getFont().getSize() * text.length() / 4), bandY + (gc.getFont().getSize() / 4));
        gc.strokeText(text, bandX - (gc.getFont().getSize() * text.length() / 4), bandY + (gc.getFont().getSize() / 4));

        if (band.equals(highlightedBand)) {
            gc.setStroke(Color.YELLOW);
            gc.setLineWidth(3);
            gc.strokeOval(bandX - size / 2 - 2, bandY - size / 2 - 2, size + 4, size + 4);
        }

        if (band.isNewOrUpdated()) {
            gc.save();
            gc.setStroke(Color.CYAN);
            gc.setLineWidth(5);
            gc.strokeOval(bandX - size * 0.75, bandY - size * 0.75, size * 1.5, size * 1.5);
            gc.restore();
            band.setNewOrUpdated(false);
        }
    }


    private void handleMouseMoved(MouseEvent event) {
        MusicBand bandUnderMouse = getBandAt(event.getX(), event.getY());
        if (bandUnderMouse != highlightedBand) {
            highlightedBand = bandUnderMouse;
            redraw();
        }
    }

    public MusicBand getBandAt(double mouseX, double mouseY) {
        if (bands == null) return null;

        for (MusicBand band : bands) {
            if (band.getCoordinates() == null) continue;

            double bandX = canvas.getWidth() / 2 + band.getCoordinates().getX() * SCALE_FACTOR;
            double bandY = canvas.getHeight() / 2 - band.getCoordinates().getY() * SCALE_FACTOR;
            double size = Math.max(10, band.getNumberOfParticipants() * 0.5);

            double distance = Math.sqrt(Math.pow(mouseX - bandX, 2) + Math.pow(mouseY - bandY, 2));
            if (distance <= size / 2) {
                return band;
            }
        }
        return null;
    }
}