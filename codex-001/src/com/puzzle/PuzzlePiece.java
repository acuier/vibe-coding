package com.puzzle;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * A single puzzle tile holding a sub-image and its correct grid position.
 */
public class PuzzlePiece extends JPanel {
    private static final int GAP = 2;

    private final BufferedImage image;
    private final int correctRow;
    private final int correctCol;
    private final int tileW;
    private final int tileH;

    private boolean selected;

    public PuzzlePiece(BufferedImage image, int correctRow, int correctCol) {
        this.image = image;
        this.correctRow = correctRow;
        this.correctCol = correctCol;
        this.tileW = image.getWidth();
        this.tileH = image.getHeight();
        setPreferredSize(new Dimension(tileW, tileH));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public int getCorrectRow() { return correctRow; }
    public int getCorrectCol() { return correctCol; }
    public boolean isSelected() { return selected; }

    public void setSelected(boolean s) {
        this.selected = s;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw the image tile
        g2.drawImage(image, 0, 0, tileW, tileH, null);

        // Border
        if (selected) {
            g2.setColor(new Color(0, 120, 215, 220));
            g2.setStroke(new BasicStroke(4));
        } else {
            g2.setColor(new Color(60, 60, 60, 120));
            g2.setStroke(new BasicStroke(1));
        }
        g2.drawRect(0, 0, tileW - 1, tileH - 1);

        // Inner shadow when selected
        if (selected) {
            g2.setColor(new Color(0, 120, 215, 40));
            g2.fillRect(2, 2, tileW - 4, tileH - 4);
        }

        g2.dispose();
    }
}
