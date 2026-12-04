package org.example;

import java.util.ArrayList;
import java.util.List;

/**
 * Обучение агента методом Q-learning.
 */
public class Training {

    private final World world;
    private final QLearning qLearning;

    private List<Action> plan = new ArrayList<>();

    public Training(World world, QLearning qLearning) {
        if (world == null || qLearning == null) {
            throw new IllegalArgumentException(
                    "World и QLearning не должны быть null."
            );
        }

        this.world = world;
        this.qLearning = qLearning;
    }

    public void runEpisodes(int episodes) {
        if (episodes <= 0) {
            throw new IllegalArgumentException(
                    "Количество эпох должно быть больше нуля."
            );
        }

        qLearning.resetTraining();

        for (int episode = 0; episode < episodes; episode++) {
            runEpisode(true);
        }

        qLearning.finishTraining();

        // Проверяем поведение, полученное из Q-таблицы.
        plan = runEpisode(false);
    }

    private List<Action> runEpisode(boolean explore) {
        int x = world.getHunterX();
        int y = world.getHunterY();

        Hunter.Direction direction = Hunter.Direction.EAST;

        boolean wumpusKilled = false;
        boolean arrowAvailable = true;
        boolean goldTaken = false;

        List<Action> actions = new ArrayList<>();

        boolean[][] visited = new boolean[world.getSize()][world.getSize()];
        visited[y][x] = true;

        int maxSteps = world.getSize() * world.getSize() * 15;

        for (int step = 0; step < maxSteps; step++) {

            Action action = qLearning.choose(
                    x,
                    y,
                    direction,
                    wumpusKilled,
                    arrowAvailable,
                    explore
            );

            int nx = x;
            int ny = y;

            Hunter.Direction nextDirection = direction;

            boolean nextWumpusKilled = wumpusKilled;
            boolean nextArrowAvailable = arrowAvailable;

            boolean terminal = false;

            double reward = Reward.STEP;

            switch (action) {

                case TURN_LEFT:
                    nextDirection = direction.left();
                    break;

                case TURN_RIGHT:
                    nextDirection = direction.right();
                    break;

                case FORWARD:
                    nx += direction.dx;
                    ny += direction.dy;

                    if (!world.inBounds(nx, ny)) {
                        nx = x;
                        ny = y;
                        reward = -5;

                    } else if (world.hasPit(nx, ny)
                            || (world.hasWumpus(nx, ny) && !wumpusKilled)) {

                        reward = Reward.DANGER;
                        terminal = true;

                    } else if (!visited[ny][nx]) {
                        reward = Reward.NEW_CELL;
                    }

                    break;

                case SHOOT:
                    if (!arrowAvailable) {
                        reward = -5;
                        break;
                    }

                    if (world.smellAt(x, y)) {
                        nextArrowAvailable = false;

                        int tx = x + direction.dx;
                        int ty = y + direction.dy;

                        if (world.hasWumpus(tx, ty) && !wumpusKilled) {
                            nextWumpusKilled = true;
                            reward = Reward.KILL_WUMPUS;
                        } else {
                            reward = -8;
                        }
                    } else {
                        reward = -4;
                    }

                    break;

                case TAKE_GOLD:
                    if (wumpusKilled
                            && world.hasGold(x, y)
                            && !goldTaken) {

                        goldTaken = true;
                        reward = Reward.GOLD;
                        terminal = true;

                    } else {
                        reward = -5;
                    }

                    break;
            }

            actions.add(action);

            qLearning.update(
                    x,
                    y,
                    direction,
                    wumpusKilled,
                    arrowAvailable,
                    action,
                    reward,
                    nx,
                    ny,
                    nextDirection,
                    nextWumpusKilled,
                    nextArrowAvailable,
                    terminal
            );

            x = nx;
            y = ny;

            direction = nextDirection;
            wumpusKilled = nextWumpusKilled;
            arrowAvailable = nextArrowAvailable;

            if (world.inBounds(x, y)) {
                visited[y][x] = true;
            }

            if (terminal) {
                return goldTaken ? actions : new ArrayList<>();
            }
        }

        return new ArrayList<>();
    }

    public List<Action> getPlan() {
        return new ArrayList<>(plan);
    }
}