
package org.example;

import java.util.*;

public class World {

    private final int size;
    private final Cell[][] cells;

    private final Random random = new Random();

    private final int hunterX;
    private final int hunterY;

    private int wumpusX;
    private int wumpusY;

    private int goldX;
    private int goldY;

    private boolean wumpusAlive = true;

    // Клетки, которые нельзя занимать ямами.
    private final boolean[][] safePath;

    public World(int size) {

        this.size = Math.max(4, Math.min(12, size));

        cells = new Cell[this.size][this.size];
        safePath = new boolean[this.size][this.size];

        hunterX = 0;
        hunterY = this.size - 1;

        generate();
    }

    /**
     * Генерация новой пещеры.
     */
    private void generate() {

        // Очищаем карту.
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {

                cells[y][x] = new Cell(Cell.Type.EMPTY);
                safePath[y][x] = false;
            }
        }

        // Начальная позиция охотника.
        cells[hunterY][hunterX].setType(Cell.Type.START);

        wumpusAlive = true;

        // Выбираем позицию Вампуса так, чтобы рядом
        // обязательно была клетка для размещения золота.
        List<int[]> candidates = new ArrayList<>();

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {

                if (x == hunterX && y == hunterY) {
                    continue;
                }

                boolean hasGoldPosition = false;

                for (int[] neighbor : neighbors(x, y)) {

                    if (neighbor[0] != hunterX || neighbor[1] != hunterY) {
                        hasGoldPosition = true;
                        break;
                    }
                }

                if (hasGoldPosition) {
                    candidates.add(new int[]{x, y});
                }
            }
        }

        Collections.shuffle(candidates, random);

        // Пробуем разместить Вампуса и золото так,
        // чтобы от старта существовал безопасный путь.
        boolean placed = false;

        for (int[] candidate : candidates) {

            int wx = candidate[0];
            int wy = candidate[1];

            List<int[]> goldPositions = neighbors(wx, wy);

            goldPositions.removeIf(
                    p -> p[0] == hunterX && p[1] == hunterY
            );

            Collections.shuffle(goldPositions, random);

            for (int[] goldPosition : goldPositions) {

                int gx = goldPosition[0];
                int gy = goldPosition[1];

                // Проверяем, существует ли путь от старта до золота,
                // не проходящий через Вампуса.
                List<int[]> route = findSafeRoute(
                        hunterX,
                        hunterY,
                        gx,
                        gy,
                        wx,
                        wy
                );

                if (route != null) {

                    wumpusX = wx;
                    wumpusY = wy;

                    goldX = gx;
                    goldY = gy;

                    cells[wumpusY][wumpusX].setType(Cell.Type.WUMPUS);
                    cells[goldY][goldX].setType(Cell.Type.GOLD);

                    for (int[] point : route) {
                        safePath[point[1]][point[0]] = true;
                    }

                    placed = true;
                    break;
                }
            }

            if (placed) {
                break;
            }
        }

        if (!placed) {
            throw new IllegalStateException(
                    "Не удалось разместить Вампуса и золото."
            );
        }

        // Размещаем ямы.
        placePits();
    }

    /**
     * Поиск безопасного пути от старта до золота.
     * Путь не должен проходить через клетку Вампуса.
     */
    /**
     * Формирует простой безопасный маршрут для защиты клеток от размещения ям.
     * Это не алгоритм поиска пути: используется фиксированное движение по строке и столбцу.
     */
    private List<int[]> findSafeRoute(
            int startX, int startY, int targetX, int targetY, int blockedX, int blockedY) {
        List<int[]> route = new ArrayList<>();
        int x = startX;
        int y = startY;
        route.add(new int[]{x, y});

        while (x != targetX) {
            int nextX = x + Integer.signum(targetX - x);
            if (nextX == blockedX && y == blockedY) return null;
            x = nextX;
            route.add(new int[]{x, y});
        }
        while (y != targetY) {
            int nextY = y + Integer.signum(targetY - y);
            if (x == blockedX && nextY == blockedY) return null;
            y = nextY;
            route.add(new int[]{x, y});
        }
        return route;
    }

    /**
     * Размещение ям без соприкосновения сторонами.
     */
    private void placePits() {
        int target = Math.max(2, (size * size) / 6);
        List<int[]> candidates = new ArrayList<>();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (cells[y][x].getType() == Cell.Type.EMPTY && !safePath[y][x])
                    candidates.add(new int[]{x, y});
            }
        }
        // Разбиваем карту на условные зоны и перемешиваем кандидатов
        // внутри каждой зоны, чтобы ямы не концентрировались в одном месте.
        int divisions = Math.min(3, size);
        List<List<int[]>> buckets = new ArrayList<>();
        for (int i = 0; i < divisions * divisions; i++) buckets.add(new ArrayList<>());
        for (int[] p : candidates) {
            int bx = Math.min(divisions - 1, p[0] * divisions / size);
            int by = Math.min(divisions - 1, p[1] * divisions / size);
            buckets.get(by * divisions + bx).add(p);
        }
        for (List<int[]> bucket : buckets) Collections.shuffle(bucket, random);
        List<int[]> balanced = new ArrayList<>();
        boolean added;
        do {
            added = false;
            for (List<int[]> bucket : buckets) {
                if (!bucket.isEmpty()) { balanced.add(bucket.remove(0)); added = true; }
            }
        } while (added);
        int placed = 0;
        for (int[] point : balanced) {
            if (placed >= target) break;
            int x = point[0], y = point[1];
            boolean adjacentPit = false;
            for (int[] n : neighbors(x, y))
                if (cells[n[1]][n[0]].getType() == Cell.Type.PIT) { adjacentPit = true; break; }
            if (!adjacentPit) { cells[y][x].setType(Cell.Type.PIT); placed++; }
        }
    }

    /** Удаляет золото из клетки после его получения. */
    public void takeGold(int x, int y) {
        if (inBounds(x, y) && cells[y][x].getType() == Cell.Type.GOLD)
            cells[y][x].setType(Cell.Type.EMPTY);
    }

    /**
     * Получение соседних клеток по четырём сторонам.
     * Диагонали не учитываются.
     */
    public List<int[]> neighbors(int x, int y) {

        List<int[]> result = new ArrayList<>();

        int[][] directions = {
                {0, -1},
                {1, 0},
                {0, 1},
                {-1, 0}
        };

        for (int[] direction : directions) {

            int nx = x + direction[0];
            int ny = y + direction[1];

            if (inBounds(nx, ny)) {
                result.add(new int[]{nx, ny});
            }
        }

        return result;
    }

    /**
     * Проверка координат.
     */
    public boolean inBounds(int x, int y) {

        return x >= 0
                && y >= 0
                && x < size
                && y < size;
    }

    public int getSize() {
        return size;
    }

    public Cell getCell(int x, int y) {

        if (!inBounds(x, y)) {
            throw new IndexOutOfBoundsException(
                    "Клетка находится за пределами карты: " + x + ", " + y
            );
        }

        return cells[y][x];
    }

    public int getHunterX() {
        return hunterX;
    }

    public int getHunterY() {
        return hunterY;
    }

    public int getWumpusX() {
        return wumpusX;
    }

    public int getWumpusY() {
        return wumpusY;
    }

    public int getGoldX() {
        return goldX;
    }

    public int getGoldY() {
        return goldY;
    }

    public boolean isWumpusAlive() {
        return wumpusAlive;
    }

    public boolean hasPit(int x, int y) {

        return inBounds(x, y)
                && cells[y][x].getType() == Cell.Type.PIT;
    }

    public boolean hasGold(int x, int y) {

        return inBounds(x, y)
                && cells[y][x].getType() == Cell.Type.GOLD;
    }

    public boolean hasWumpus(int x, int y) {

        return wumpusAlive
                && x == wumpusX
                && y == wumpusY;
    }

    /**
     * Убийство Вампуса.
     * Его клетка становится пустой.
     */
    public void killWumpus() {

        if (wumpusAlive) {

            wumpusAlive = false;

            cells[wumpusY][wumpusX].setType(Cell.Type.EMPTY);
        }
    }

    /**
     * Проверка наличия ветерка рядом с ямой.
     */
    public boolean breezeAt(int x, int y) {

        for (int[] neighbor : neighbors(x, y)) {

            if (hasPit(neighbor[0], neighbor[1])) {
                return true;
            }
        }

        return false;
    }

    /**
     * Проверка запаха рядом с Вампусом.
     */
    public boolean smellAt(int x, int y) {

        if (!wumpusAlive) {
            return false;
        }

        for (int[] neighbor : neighbors(x, y)) {

            if (hasWumpus(neighbor[0], neighbor[1])) {
                return true;
            }
        }

        return false;
    }

    /**
     * Обновление ощущений охотника.
     */
    public void updatePercepts(
            int x,
            int y,
            boolean bump,
            boolean scream
    ) {

        if (!inBounds(x, y)) {
            return;
        }

        cells[y][x].setPercepts(
                breezeAt(x, y),
                smellAt(x, y),
                hasGold(x, y),
                bump,
                scream
        );
    }
}
