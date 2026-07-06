package com.puzzle;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The puzzle board – splits a generated image into tiles,
 * shuffles them, and lets the user click two tiles to swap.
 */
public class PuzzleBoard extends JPanel {
    private static final int PIECE_SIZE = 120;

    private final int rows;
    private final int cols;
    private final List<PuzzlePiece> pieces = new ArrayList<>();
    private final JPanel gridPanel;
    private final JLabel movesLabel;
    private final JLabel statusLabel;

    private PuzzlePiece firstSelected;
    private int moves;
    private boolean gameOver;

    public PuzzleBoard(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setPreferredSize(new Dimension(cols * (PIECE_SIZE + 4) + 48, rows * (PIECE_SIZE + 4) + 120));

        // ---- Top bar ----
        JPanel top = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        top.setBackground(new Color(245, 245, 245));

        movesLabel = new JLabel("步数: 0");
        movesLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 16));

        statusLabel = new JLabel("点击两个碎片交换位置");
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 16));
        statusLabel.setForeground(new Color(80, 80, 80));

        JButton shuffleBtn = new JButton("重新打乱");
        shuffleBtn.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        shuffleBtn.addActionListener(e -> initGame(generateImage()));

        JButton newBtn = new JButton("新图片");
        newBtn.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        newBtn.addActionListener(e -> initGame(generateImage()));

        top.add(movesLabel);
        top.add(statusLabel);
        top.add(shuffleBtn);
        top.add(newBtn);

        add(top, BorderLayout.NORTH);

        // ---- Grid ----
        gridPanel = new JPanel(new GridLayout(rows, cols, 2, 2));
        gridPanel.setBackground(new Color(200, 200, 200));
        add(gridPanel, BorderLayout.CENTER);

        initGame(generateImage());
    }

    // ---------------------------------------------------------------
    //  Generate a colourful abstract image as puzzle source
    // ---------------------------------------------------------------
    private BufferedImage generateImage() {
        int w = cols * PIECE_SIZE;
        int h = rows * PIECE_SIZE;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Background gradient
        GradientPaint gp = new GradientPaint(0, 0, new Color(25, 60, 140),
                w, h, new Color(200, 60, 80));
        g.setPaint(gp);
        g.fillRect(0, 0, w, h);

        // Geometric shapes to make tile recognition easy
        g.setColor(new Color(255, 220, 50, 180));
        g.fillOval(w / 6, h / 6, w * 2 / 3, h * 2 / 3);

        g.setColor(new Color(50, 220, 120, 160));
        g.fillRect(w / 4, h / 3, w / 2, h / 3);

        g.setColor(new Color(255, 100, 100, 150));
        int[] xs = {w / 2, w * 3 / 4, w * 5 / 8, w * 3 / 8, w / 4};
        int[] ys = {h / 5, h * 2 / 5, h * 4 / 5, h * 4 / 5, h * 2 / 5};
        g.fillPolygon(xs, ys, 5);

        // Grid lines hint
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke(1));
        for (int r = 0; r <= rows; r++) {
            g.drawLine(0, r * PIECE_SIZE, w, r * PIECE_SIZE);
        }
        for (int c = 0; c <= cols; c++) {
            g.drawLine(c * PIECE_SIZE, 0, c * PIECE_SIZE, h);
        }

        // "拼图" text
        g.setFont(new Font("Serif", Font.BOLD, 48));
        g.setColor(new Color(255, 255, 255, 100));
        FontMetrics fm = g.getFontMetrics();
        String txt = "拼图";
        int tx = (w - fm.stringWidth(txt)) / 2;
        int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(txt, tx, ty);

        g.dispose();
        return img;
    }

    // ---------------------------------------------------------------
    //  Initialise / reset the game
    // ---------------------------------------------------------------
    private void initGame(BufferedImage source) {
        gridPanel.removeAll();
        pieces.clear();
        firstSelected = null;
        moves = 0;
        gameOver = false;
        movesLabel.setText("步数: 0");
        statusLabel.setText("点击两个碎片交换位置");
        statusLabel.setForeground(new Color(80, 80, 80));

        int tileW = source.getWidth() / cols;
        int tileH = source.getHeight() / rows;

        // Create pieces
        List<PuzzlePiece> tmp = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                BufferedImage sub = source.getSubimage(c * tileW, r * tileH, tileW, tileH);
                PuzzlePiece piece = new PuzzlePiece(sub, r, c);
                piece.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override
                    public void mouseClicked(java.awt.event.MouseEvent e) {
                        onPieceClick((PuzzlePiece) e.getSource());
                    }
                });
                tmp.add(piece);
            }
        }

        // Shuffle (ensure not solved)
        do {
            Collections.shuffle(tmp);
        } while (isSolvedInternal(tmp));

        pieces.addAll(tmp);
        for (PuzzlePiece p : pieces) gridPanel.add(p);

        gridPanel.revalidate();
        gridPanel.repaint();
    }

    // ---------------------------------------------------------------
    //  Click handling – select two pieces and swap
    // ---------------------------------------------------------------
    private void onPieceClick(PuzzlePiece clicked) {
        if (gameOver) return;

        if (firstSelected == null) {
            // First selection
            firstSelected = clicked;
            clicked.setSelected(true);
            statusLabel.setText("请点击第二个碎片");
        } else if (firstSelected == clicked) {
            // Deselect
            clicked.setSelected(false);
            firstSelected = null;
            statusLabel.setText("点击两个碎片交换位置");
        } else {
            // Second selection – perform swap
            swapPieces(firstSelected, clicked);
            firstSelected.setSelected(false);
            firstSelected = null;
            moves++;
            movesLabel.setText("步数: " + moves);

            if (isSolved()) {
                gameOver = true;
                statusLabel.setText("🎉 恭喜完成！共 " + moves + " 步");
                statusLabel.setForeground(new Color(0, 150, 0));
            } else {
                statusLabel.setText("点击两个碎片交换位置");
            }
        }
    }

private void swapPieces(PuzzlePiece a, PuzzlePiece b) {
    int idxA = pieces.indexOf(a);
    int idxB = pieces.indexOf(b);
    if (idxA < 0 || idxB < 0) return;

    // Swap in list
    pieces.set(idxA, b);
    pieces.set(idxB, a);

    // Rebuild grid to reflect new order
    gridPanel.removeAll();
    for (PuzzlePiece p : pieces) gridPanel.add(p);
    gridPanel.revalidate();
    gridPanel.repaint();
}

    // ---------------------------------------------------------------
    //  Solved check
    // ---------------------------------------------------------------
    private boolean isSolved() {
        return isSolvedInternal(pieces);
    }

    private boolean isSolvedInternal(List<PuzzlePiece> list) {
        for (int i = 0; i < list.size(); i++) {
            PuzzlePiece p = list.get(i);
            int expectedRow = i / cols;
            int expectedCol = i % cols;
            if (p.getCorrectRow() != expectedRow || p.getCorrectCol() != expectedCol) {
                return false;
            }
        }
        return true;
    }
}
