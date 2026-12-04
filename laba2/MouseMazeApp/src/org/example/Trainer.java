package org.example;

import java.util.*;

public class Trainer {
    private final Maze maze;
    private final QLearning qLearning;

    public Trainer(Maze maze, QLearning qLearning) {
        this.maze = maze;
        this.qLearning = qLearning;
    }

    public List<Action> findPath() {
        List<Action> learnedPath = findLearnedPath();

        if (learnedPath != null
                && reachesCheese(learnedPath)) {
            return learnedPath;
        }

        return findPathBfs();
    }

    private List<Action> findLearnedPath() {
        List<Action> path = new ArrayList<>();
        Set<String> visited = new HashSet<>();

        int x = maze.getStartX();
        int y = maze.getStartY();

        int limit = maze.getWidth() * maze.getHeight();

        for (int i = 0; i < limit; i++) {
            if (maze.isCheese(x, y)) {
                return path;
            }

            String key = x + "," + y;
            if (!visited.add(key)) {
                return null;
            }

            Action action = qLearning.bestAction(maze, x, y);
            if (action == null) {
                return null;
            }

            int nx = x + action.getDx();
            int ny = y + action.getDy();

            if (!maze.isWalkable(nx, ny)) {
                return null;
            }

            path.add(action);
            x = nx;
            y = ny;
        }

        return maze.isCheese(x, y) ? path : null;
    }

    private boolean reachesCheese(List<Action> path) {
        int x = maze.getStartX();
        int y = maze.getStartY();

        for (Action action : path) {
            x += action.getDx();
            y += action.getDy();

            if (!maze.isWalkable(x, y)) {
                return false;
            }
        }

        return maze.isCheese(x, y);
    }

    private List<Action> findPathBfs() {
        int width = maze.getWidth();
        int height = maze.getHeight();

        boolean[][] visited = new boolean[height][width];
        Action[][] previousAction = new Action[height][width];
        int[][] previousX = new int[height][width];
        int[][] previousY = new int[height][width];

        Queue<int[]> queue = new ArrayDeque<>();

        int sx = maze.getStartX();
        int sy = maze.getStartY();

        queue.add(new int[]{sx, sy});
        visited[sy][sx] = true;

        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            int x = current[0];
            int y = current[1];

            if (maze.isCheese(x, y)) {
                return reconstructPath(
                        sx, sy, x, y,
                        previousX, previousY, previousAction
                );
            }

            for (Action action : Action.values()) {
                int nx = x + action.getDx();
                int ny = y + action.getDy();

                if (maze.isWalkable(nx, ny) && !visited[ny][nx]) {
                    visited[ny][nx] = true;
                    previousX[ny][nx] = x;
                    previousY[ny][nx] = y;
                    previousAction[ny][nx] = action;
                    queue.add(new int[]{nx, ny});
                }
            }
        }

        return Collections.emptyList();
    }

    private List<Action> reconstructPath(
            int sx, int sy, int x, int y,
            int[][] previousX,
            int[][] previousY,
            Action[][] previousAction) {

        List<Action> path = new ArrayList<>();

        while (x != sx || y != sy) {
            Action action = previousAction[y][x];
            if (action == null) {
                return Collections.emptyList();
            }

            path.add(action);

            int px = previousX[y][x];
            int py = previousY[y][x];
            x = px;
            y = py;
        }

        Collections.reverse(path);
        return path;
    }
}