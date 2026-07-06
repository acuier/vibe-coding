package com.puzzle;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/**
 * 控制台版拼图游戏 – 支持内置主题 + 加载本地图片
 * 命令:
 *   交换:  swap <r1> <c1> <r2> <c2>  或直接 4 个数字
 *   图片:  image <n>  切换主题 (1~N)
 *   加载:  load <文件路径>  加载本地图片
 *   帮助:  h / help
 *   退出:  q
 */
public class ConsolePuzzle {
    private static final int ROWS = 4;
    private static final int COLS = 4;
    private static final int TOTAL = ROWS * COLS;
    private static final int BUILTIN_COUNT = 5;
    private static final int CUSTOM_IMAGE_IDX = BUILTIN_COUNT; // index 5
    private static final int THUMB_W = 3;  // 每个碎片缩略图宽度（字符数）
    private static final int THUMB_H = 3;  // 每个碎片缩略图高度（字符数）

    // ========== 内置图片主题 ==========

    private static final String[] IMAGE_NAMES = {
        "数字", "大写字母", "小写字母", "符号", "希腊字母"
    };

    private static final String[][] IMAGES = {
        {" 0"," 1"," 2"," 3"," 4"," 5"," 6"," 7",
         " 8"," 9","10","11","12","13","14","15"},
        {" A"," B"," C"," D"," E"," F"," G"," H",
         " I"," J"," K"," L"," M"," N"," O"," P"},
        {" a"," b"," c"," d"," e"," f"," g"," h",
         " i"," j"," k"," l"," m"," n"," o"," p"},
        {"★","◆","●","▲","♪","♣","☀","☁",
         "☂","✿","❀","♠","♥","♦","♤","♧"},
        {"Α","Β","Γ","Δ","Ε","Ζ","Η","Θ",
         "Ι","Κ","Λ","Μ","Ν","Ξ","Ο","Π"},
    };

    // ========== 游戏状态 ==========

    private final int[][] board;           // board[r][c] = piece id
    private final int[][] correctPos;      // correctPos[pieceId] = {row, col}
    private int currentImage;              // 当前主题索引
    private int moves;

    // 自定义图片
    private BufferedImage loadedImage;
    private String loadedImagePath;
    private String[][][] loadedThumbs;     // loadedThumbs[pieceId][ty][tx] = ANSI colored cell

    public ConsolePuzzle() {
        board = new int[ROWS][COLS];
        correctPos = new int[TOTAL][2];
        currentImage = 0;

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int id = r * COLS + c;
                board[r][c] = id;
                correctPos[id][0] = r;
                correctPos[id][1] = c;
            }
        }
    }

    // ========== 接口方法 ==========

    public void setImage(int n) {
        if (n >= 0 && n <= CUSTOM_IMAGE_IDX) currentImage = n;
    }

    public boolean isCustomImageMode() {
        return currentImage == CUSTOM_IMAGE_IDX && loadedImage != null;
    }

    public String getImageName() {
        if (currentImage == CUSTOM_IMAGE_IDX) {
            return loadedImage != null
                ? "自定义图片 (" + new File(loadedImagePath).getName() + ")"
                : "自定义图片 (未加载)";
        }
        return IMAGE_NAMES[currentImage];
    }

    public int getImageCount() {
        return loadedImage != null ? CUSTOM_IMAGE_IDX + 1 : CUSTOM_IMAGE_IDX;
    }

    /** 加载本地图片文件 */
    public boolean loadImage(String path) {
        try {
            BufferedImage img = ImageIO.read(new File(path));
            if (img == null) {
                System.out.println("⚠ 无法读取图片文件: " + path);
                return false;
            }
            loadedImage = img;
            loadedImagePath = path;
            precomputeThumbnails();
            System.out.println("✅ 已加载图片: " + new File(path).getName()
                + " (" + img.getWidth() + "x" + img.getHeight() + ")");
            return true;
        } catch (Exception e) {
            System.out.println("⚠ 加载图片失败: " + e.getMessage());
            return false;
        }
    }

    /** 预计算每个碎片的彩色缩略图 */
    private void precomputeThumbnails() {
        int imgW = loadedImage.getWidth();
        int imgH = loadedImage.getHeight();
        int tileW = imgW / COLS;
        int tileH = imgH / ROWS;
        loadedThumbs = new String[TOTAL][THUMB_H][THUMB_W];

        for (int pieceId = 0; pieceId < TOTAL; pieceId++) {
            int pr = correctPos[pieceId][0];  // 该碎片在原图中的行
            int pc = correctPos[pieceId][1];  // 该碎片在原图中的列
            int originX = pc * tileW;
            int originY = pr * tileH;

            for (int ty = 0; ty < THUMB_H; ty++) {
                for (int tx = 0; tx < THUMB_W; tx++) {
                    int sx = originX + tx * tileW / THUMB_W;
                    int sy = originY + ty * tileH / THUMB_H;
                    int ex = Math.min(originX + (tx + 1) * tileW / THUMB_W, originX + tileW);
                    int ey = Math.min(originY + (ty + 1) * tileH / THUMB_H, originY + tileH);

                    long sumR = 0, sumG = 0, sumB = 0;
                    int count = 0;
                    for (int y = sy; y < ey; y++) {
                        for (int x = sx; x < ex; x++) {
                            int rgb = loadedImage.getRGB(x, y);
                            sumR += (rgb >> 16) & 0xFF;
                            sumG += (rgb >> 8) & 0xFF;
                            sumB += rgb & 0xFF;
                            count++;
                        }
                    }
                    int r = (int)(sumR / count);
                    int g = (int)(sumG / count);
                    int b = (int)(sumB / count);
                    loadedThumbs[pieceId][ty][tx] =
                        String.format("\u001B[48;2;%d;%d;%dm \u001B[0m", r, g, b);
                }
            }
        }
    }

    // ========== 游戏玩法 ==========

    public void swap(int r1, int c1, int r2, int c2) {
        int tmp = board[r1][c1];
        board[r1][c1] = board[r2][c2];
        board[r2][c2] = tmp;
        moves++;
    }

    public boolean isSolved() {
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int id = board[r][c];
                if (correctPos[id][0] != r || correctPos[id][1] != c)
                    return false;
            }
        return true;
    }

    public int getMoves() { return moves; }
    public int getCurrentImageIdx() { return currentImage; }
    public int[][] getBoard() { return board; }

    // ========== 显示 ==========

    /** 根据当前模式显示拼图 */
    private void display() {
        if (isCustomImageMode()) {
            displayImageBoard();
        } else {
            displayLabelBoard();
        }
    }

    /** 标签模式 (内置主题) */
    private void displayLabelBoard() {
        System.out.println();
        System.out.print("┌───");
        for (int c = 1; c < COLS; c++) System.out.print("┬───");
        System.out.println("┐");

        for (int r = 0; r < ROWS; r++) {
            System.out.print("│");
            for (int c = 0; c < COLS; c++) {
                int id = board[r][c];
                boolean correct = (correctPos[id][0] == r && correctPos[id][1] == c);
                String label = IMAGES[currentImage][id];
                if (correct) {
                    System.out.print("\u001B[32m " + label + " \u001B[0m│");
                } else {
                    System.out.print(" " + label + " │");
                }
            }
            System.out.println();
            if (r < ROWS - 1) {
                System.out.print("├───");
                for (int c = 1; c < COLS; c++) System.out.print("┼───");
                System.out.println("┤");
            }
        }
        System.out.print("└───");
        for (int c = 1; c < COLS; c++) System.out.print("┴───");
        System.out.println("┘");
    }

    /** 彩色色块模式 (自定义图片) */
    private void displayImageBoard() {
        System.out.println();

        // 顶边框: ┌───┬───┬───┬───┐ (3个色块宽度)
        System.out.print("┌");
        for (int c = 0; c < COLS; c++) {
            for (int i = 0; i < THUMB_W; i++) System.out.print("──");
            if (c < COLS - 1) System.out.print("┬");
        }
        System.out.println("┐");

        for (int r = 0; r < ROWS; r++) {
            // 每个碎片的 ty 行
            for (int ty = 0; ty < THUMB_H; ty++) {
                System.out.print("│");
                for (int c = 0; c < COLS; c++) {
                    int pieceId = board[r][c];
                    for (int tx = 0; tx < THUMB_W; tx++) {
                        System.out.print(loadedThumbs[pieceId][ty][tx]);
                    }
                    if (c < COLS - 1) System.out.print("│");
                }
                System.out.println("│");
            }
            // 行间边框
            if (r < ROWS - 1) {
                System.out.print("├");
                for (int c = 0; c < COLS; c++) {
                    for (int i = 0; i < THUMB_W; i++) System.out.print("──");
                    if (c < COLS - 1) System.out.print("┼");
                }
                System.out.println("┤");
            }
        }
        // 底边框
        System.out.print("└");
        for (int c = 0; c < COLS; c++) {
            for (int i = 0; i < THUMB_W; i++) System.out.print("──");
            if (c < COLS - 1) System.out.print("┴");
        }
        System.out.println("┘");
    }

    private void printHelp() {
        System.out.println("━━━ 命令 ━━━");
        System.out.println("  swap <r1> <c1> <r2> <c2>  或直接 4 个数字  交换两块碎片");
        System.out.println("  image <n>                   切换图片主题 (1~" + getImageCount() + ")");
        System.out.println("  load <文件路径>              加载本地图片");
        System.out.println("  h / help                    显示帮助");
        System.out.println("  q                           退出");
        System.out.println("━━━━━━━━━━━");
    }

    private void printAvailableImages() {
        System.out.println("可用图片主题:");
        for (int i = 0; i < BUILTIN_COUNT; i++) {
            System.out.printf("  %d. %s\n", i + 1, IMAGE_NAMES[i]);
        }
        if (loadedImage != null) {
            System.out.printf("  %d. 自定义图片 (%s)\n", CUSTOM_IMAGE_IDX + 1,
                new File(loadedImagePath).getName());
        }
    }

    // ========== 主循环 ==========

    public void play() {
        shuffle();
        moves = 0;
        Scanner scanner = new Scanner(System.in);

        System.out.println("\n===== 老崔的拼图游戏 =====");
        printHelp();

        while (true) {
            display();
            System.out.printf("[步数: %d | 图片: %s (%d/%d)]\n> ",
                moves, getImageName(), currentImage + 1, getImageCount());

            String line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split("\\s+");
            String cmd = parts[0].toLowerCase();

            switch (cmd) {
                case "q": case "quit":
                    System.out.println("再见！");
                    scanner.close();
                    return;

                case "h": case "help":
                    printHelp();
                    printAvailableImages();
                    continue;

                case "i": case "image":
                    handleImageCommand(parts);
                    continue;

                case "l": case "load":
                    handleLoadCommand(parts);
                    continue;

                case "s": case "swap":
                    if (parts.length >= 5) {
                        parts = Arrays.copyOfRange(parts, 1, parts.length);
                    } else {
                        System.out.println("用法: swap <r1> <c1> <r2> <c2>");
                        continue;
                    }
                    break;
            }

            // 4 个数字 → 交换
            if (parts.length == 4) {
                handleSwap(parts);
            } else if (!cmd.equals("s") && !cmd.equals("swap")) {
                System.out.println("⚠ 无法识别的命令，输入 h 查看帮助");
            }
        }
    }

    private void handleImageCommand(String[] parts) {
        if (parts.length < 2) {
            System.out.println("当前图片: " + getImageName() + " (" + (currentImage + 1) + ")");
            printAvailableImages();
            return;
        }
        try {
            int idx = Integer.parseInt(parts[1]) - 1;
            if (idx >= 0 && idx < getImageCount()) {
                setImage(idx);
                System.out.println("已切换到: " + getImageName());
            } else {
                System.out.println("图片编号范围: 1~" + getImageCount());
            }
        } catch (NumberFormatException e) {
            System.out.println("⚠ 无效的图片编号");
        }
    }

    private void handleLoadCommand(String[] parts) {
        if (parts.length < 2) {
            System.out.println("用法: load <文件路径>");
            return;
        }
        // 拼接路径（支持路径中有空格）
        String path = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length));
        if (loadImage(path)) {
            setImage(CUSTOM_IMAGE_IDX);
        }
    }

    private void handleSwap(String[] parts) {
        try {
            int r1 = Integer.parseInt(parts[0]);
            int c1 = Integer.parseInt(parts[1]);
            int r2 = Integer.parseInt(parts[2]);
            int c2 = Integer.parseInt(parts[3]);

            if (outOfBounds(r1, c1) || outOfBounds(r2, c2)) {
                System.out.println("⚠ 坐标越界，请输入 0~3");
                return;
            }
            if (r1 == r2 && c1 == c2) {
                System.out.println("⚠ 两个坐标相同");
                return;
            }

            swap(r1, c1, r2, c2);

            if (isSolved()) {
                display();
                System.out.printf("🎉 恭喜完成！共 %d 步\n", moves);
                // 自动洗牌重开
                System.out.println("重新打乱，继续游戏...");
                shuffle();
                moves = 0;
            }
        } catch (NumberFormatException e) {
            System.out.println("⚠ 输入格式错误，输入 h 查看帮助");
        }
    }

    // ========== 工具方法 ==========

    private boolean outOfBounds(int r, int c) {
        return r < 0 || r >= ROWS || c < 0 || c >= COLS;
    }

    private void shuffle() {
        Random rand = new Random();
        for (int i = 0; i < 200; i++) {
            int r1 = rand.nextInt(ROWS);
            int c1 = rand.nextInt(COLS);
            int r2 = rand.nextInt(ROWS);
            int c2 = rand.nextInt(COLS);
            int tmp = board[r1][c1];
            board[r1][c1] = board[r2][c2];
            board[r2][c2] = tmp;
        }
        if (isSolved()) {
            int tmp = board[0][0];
            board[0][0] = board[0][1];
            board[0][1] = tmp;
        }
    }

    // ========== 入口 ==========

    public static void main(String[] args) {
        ConsolePuzzle puzzle = new ConsolePuzzle();
        // 如果传入了图片路径，启动时自动加载并切换到自定义图片模式
        if (args.length > 0) {
            if (puzzle.loadImage(args[0])) {
                puzzle.setImage(CUSTOM_IMAGE_IDX);
            }
        }
        puzzle.play();
    }
}
