package org.example;

import java.util.List;
import java.util.Random;

public class StochasticEnvironment {
    public static final double INTENDED = 0.8;
    public static final double SIDE = 0.1;
    private final int width;
    private final int height;
    private final State start;
    private final State goal;
    private final State pit;
    private final Random random = new Random();

    public StochasticEnvironment(int width, int height) {
        if (width < 3 || height < 3) throw new IllegalArgumentException("Размер поля должен быть не меньше 3 × 3.");
        this.width = width;
        this.height = height;
        this.start = new State(1, 1);
        this.goal = new State(width, height);
        this.pit = new State(width - 1, height);
    }

    public int width() { return width; }
    public int height() { return height; }
    public State start() { return start; }
    public State goal() { return goal; }
    public State pit() { return pit; }
    public boolean contains(State s) { return s.x() >= 1 && s.x() <= width && s.y() >= 1 && s.y() <= height; }
    public boolean isGoal(State s) { return goal.equals(s); }
    public boolean isPit(State s) { return pit.equals(s); }
    public boolean isTerminal(State s) { return isGoal(s) || isPit(s); }
    public double reward(State s) { return isGoal(s) ? 1.0 : isPit(s) ? -1.0 : -0.04; }

    public State nextState(State state, Action action) {
        List<Outcome> outcomes = outcomes(state, action);
        double r = random.nextDouble(), sum = 0;
        for (Outcome o : outcomes) {
            sum += o.probability();
            if (r <= sum) return o.state();
        }
        return outcomes.get(outcomes.size() - 1).state();
    }

    public List<Outcome> outcomes(State state, Action action) {
        if (isTerminal(state)) return List.of(new Outcome(state, 1.0));
        return List.of(
            new Outcome(move(state, action), INTENDED),
            new Outcome(move(state, action.left()), SIDE),
            new Outcome(move(state, action.right()), SIDE)
        );
    }

    private State move(State s, Action a) {
        int x = s.x(), y = s.y();
        switch (a) {
            case UP -> y--;
            case DOWN -> y++;
            case LEFT -> x--;
            case RIGHT -> x++;
        }
        if (x < 1 || x > width || y < 1 || y > height) return s;
        return new State(x, y);
    }

    public State step(State s, Action a) { return nextState(s, a); }
    public void resetRandom() { random.setSeed(System.nanoTime()); }
    public record Outcome(State state, double probability) {}
}
