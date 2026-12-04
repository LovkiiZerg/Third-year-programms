package org.example;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class QLearning {

    private static final int ACTION_COUNT = Action.values().length;

    private final Map<String, double[]> table = new HashMap<>();
    private final Random random = new Random();

    private double alpha = 0.25;
    private double gamma = 0.85;
    private double epsilon = 0.25;

    private String key(
            int x,
            int y,
            Hunter.Direction direction,
            boolean wumpusKilled,
            boolean arrowAvailable
    ) {
        return x + ":" + y + ":"
                + direction.ordinal() + ":"
                + (wumpusKilled ? 1 : 0) + ":"
                + (arrowAvailable ? 1 : 0);
    }

    private double[] values(
            int x,
            int y,
            Hunter.Direction direction,
            boolean wumpusKilled,
            boolean arrowAvailable
    ) {
        return table.computeIfAbsent(
                key(x, y, direction, wumpusKilled, arrowAvailable),
                k -> new double[ACTION_COUNT]
        );
    }

    public Action choose(
            int x,
            int y,
            Hunter.Direction direction,
            boolean wumpusKilled,
            boolean arrowAvailable,
            boolean explore
    ) {
        double[] q = values(
                x, y, direction, wumpusKilled, arrowAvailable
        );

        if (explore && random.nextDouble() < epsilon) {
            return Action.values()[random.nextInt(ACTION_COUNT)];
        }

        int best = 0;

        for (int i = 1; i < ACTION_COUNT; i++) {
            if (q[i] > q[best]) {
                best = i;
            }
        }

        return Action.values()[best];
    }

    public void update(
            int x,
            int y,
            Hunter.Direction direction,
            boolean wumpusKilled,
            boolean arrowAvailable,
            Action action,
            double reward,
            int nextX,
            int nextY,
            Hunter.Direction nextDirection,
            boolean nextWumpusKilled,
            boolean nextArrowAvailable,
            boolean terminal
    ) {
        if (action == null) {
            return;
        }

        double[] current = values(
                x, y, direction, wumpusKilled, arrowAvailable
        );

        double maxNext = 0;

        if (!terminal) {
            maxNext = Arrays.stream(
                    values(
                            nextX,
                            nextY,
                            nextDirection,
                            nextWumpusKilled,
                            nextArrowAvailable
                    )
            ).max().orElse(0);
        }

        int index = action.ordinal();

        current[index] += alpha * (
                reward
                        + (terminal ? 0 : gamma * maxNext)
                        - current[index]
        );
    }

    public void finishTraining() {
        epsilon = 0.0;
    }

    public void resetTraining() {
        epsilon = 0.25;
        table.clear();
    }

    public double getEpsilon() {
        return epsilon;
    }

    public int getStatesCount() {
        return table.size();
    }
}