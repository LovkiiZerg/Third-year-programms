package org.example;

import java.util.List;
import java.util.Random;

public class QLearning {
    private final double[][][] qTable;
    private final double alpha;
    private final double gamma;
    private double epsilon;
    private final Random random = new Random();

    public QLearning(int width, int height) {
        this(width, height, 0.15, 0.95, 0.25);
    }

    public QLearning(
            int width,
            int height,
            double alpha,
            double gamma,
            double epsilon) {

        this.qTable = new double[height][width][Action.values().length];
        this.alpha = alpha;
        this.gamma = gamma;
        this.epsilon = epsilon;
    }

    public void train(Maze maze, int episodes) {
        for (int episode = 0; episode < episodes; episode++) {
            trainEpisode(maze);

            // Постепенно уменьшаем случайность действий.
            epsilon = Math.max(0.02, epsilon * 0.997);
        }
    }

    private void trainEpisode(Maze maze) {
        Mouse mouse = new Mouse(maze.getStartX(), maze.getStartY());
        int maxSteps = maze.getWidth() * maze.getHeight() * 4;

        for (int step = 0; step < maxSteps; step++) {
            if (maze.isCheese(mouse.getX(), mouse.getY())) {
                break;
            }

            Action action = chooseAction(mouse, maze, true);

            int oldX = mouse.getX();
            int oldY = mouse.getY();

            int nx = oldX + action.getDx();
            int ny = oldY + action.getDy();

            double reward;

            if (!maze.isInside(nx, ny)
                    || maze.getCell(nx, ny) == Cell.WALL) {
                reward = Reward.WALL;
                nx = oldX;
                ny = oldY;
            } else {
                Cell nextCell = maze.getCell(nx, ny);
                reward = Reward.STEP;

                if (nextCell == Cell.WATER) {
                    reward += Reward.WATER;
                } else if (nextCell == Cell.TRAP) {
                    reward += Reward.TRAP;
                } else if (nextCell == Cell.CHEESE) {
                    reward = Reward.CHEESE;
                }
            }

            double oldQ = qTable[oldY][oldX][action.ordinal()];
            double maxNextQ = maxQ(maze, nx, ny);

            double updatedQ = oldQ + alpha
                    * (reward + gamma * maxNextQ - oldQ);

            qTable[oldY][oldX][action.ordinal()] = updatedQ;

            mouse.setPosition(nx, ny);

            if (maze.isCheese(nx, ny)) {
                break;
            }
        }
    }

    private Action chooseAction(Mouse mouse, Maze maze, boolean explore) {
        List<Action> actions = mouse.legalActions(maze);

        if (actions.isEmpty()) {
            return Action.UP;
        }

        if (explore && random.nextDouble() < epsilon) {
            return actions.get(random.nextInt(actions.size()));
        }

        Action best = actions.get(0);
        double bestValue = qTable[mouse.getY()][mouse.getX()]
                [best.ordinal()];

        for (Action action : actions) {
            double value = qTable[mouse.getY()][mouse.getX()]
                    [action.ordinal()];

            if (value > bestValue) {
                bestValue = value;
                best = action;
            }
        }

        return best;
    }

    private double maxQ(Maze maze, int x, int y) {
        if (maze.isCheese(x, y)) {
            return 0;
        }

        Mouse temporaryMouse = new Mouse(x, y);
        List<Action> actions = temporaryMouse.legalActions(maze);

        if (actions.isEmpty()) {
            return 0;
        }

        double max = Double.NEGATIVE_INFINITY;

        for (Action action : actions) {
            max = Math.max(
                    max,
                    qTable[y][x][action.ordinal()]
            );
        }

        return max;
    }

    public Action bestAction(Maze maze, int x, int y) {
        return chooseAction(new Mouse(x, y), maze, false);
    }
}