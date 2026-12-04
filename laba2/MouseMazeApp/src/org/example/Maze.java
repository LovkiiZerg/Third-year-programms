package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Maze {
    private final int width;
    private final int height;
    private final Cell[][] grid;
    private final Random random = new Random();

    private int startX;
    private int startY;
    private int cheeseX;
    private int cheeseY;

    public Maze(int width, int height) {
        if (width < 7 || height < 7) {
            throw new IllegalArgumentException(
                    "Размер лабиринта должен быть не меньше 7 x 7");
        }

        this.width = width % 2 == 0 ? width + 1 : width;
        this.height = height % 2 == 0 ? height + 1 : height;
        this.grid = new Cell[this.height][this.width];

        generate();
    }

    public final void generate() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                grid[y][x] = Cell.WALL;
            }
        }

        startX = 1;
        startY = 0;
        cheeseX = width - 2;
        cheeseY = height - 1;

        carve(1, 1);

        // Вход на верхней внешней границе.
        grid[startY][startX] = Cell.START;

        // Выход с сыром на нижней внешней границе.
        grid[height - 2][cheeseX] = Cell.PATH;
        grid[cheeseY][cheeseX] = Cell.CHEESE;

        addSpecialCells();
    }

    private void carve(int x, int y) {
        grid[y][x] = Cell.PATH;

        List<Action> directions =
                new ArrayList<>(List.of(Action.values()));
        Collections.shuffle(directions, random);

        for (Action direction : directions) {
            int nx = x + direction.getDx() * 2;
            int ny = y + direction.getDy() * 2;

            if (nx > 0 && nx < width - 1
                    && ny > 0 && ny < height - 1
                    && grid[ny][nx] == Cell.WALL) {

                grid[y + direction.getDy()]
                    [x + direction.getDx()] = Cell.PATH;

                carve(nx, ny);
            }
        }
    }

    private void addSpecialCells() {
        List<int[]> available = new ArrayList<>();

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                if (grid[y][x] == Cell.PATH
                        && !(x == startX && y == 1)
                        && !(x == cheeseX && y == height - 2)) {
                    available.add(new int[]{x, y});
                }
            }
        }

        Collections.shuffle(available, random);

        int specialCount = Math.min(
                Math.max(4, width * height / 12),
                available.size()
        );

        for (int i = 0; i < specialCount; i++) {
            int[] position = available.get(i);

            grid[position[1]][position[0]] =
                    random.nextDouble() < 0.55
                            ? Cell.WATER
                            : Cell.TRAP;
        }
    }

    public Cell getCell(int x, int y) {
        if (!isInside(x, y)) {
            return Cell.WALL;
        }
        return grid[y][x];
    }

    public boolean isInside(int x, int y) {
        return x >= 0 && x < width
                && y >= 0 && y < height;
    }

    public boolean isWalkable(int x, int y) {
        return isInside(x, y)
                && grid[y][x] != Cell.WALL;
    }

    public boolean isCheese(int x, int y) {
        return x == cheeseX && y == cheeseY;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getStartX() {
        return startX;
    }

    public int getStartY() {
        return startY;
    }

    public int getCheeseX() {
        return cheeseX;
    }

    public int getCheeseY() {
        return cheeseY;
    }
}