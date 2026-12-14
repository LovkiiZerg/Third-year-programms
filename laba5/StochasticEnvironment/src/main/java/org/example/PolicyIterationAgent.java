package org.example;

import java.util.*;

public class PolicyIterationAgent {
    private final StochasticEnvironment environment;
    private final double gamma;
    private final Map<State, Double> utilities = new HashMap<>();
    private final Map<State, Action> policy = new HashMap<>();
    private int iterations;

    public PolicyIterationAgent(StochasticEnvironment environment, double gamma) {
        this.environment = environment;
        this.gamma = gamma;
        initialize();
    }

    private void initialize() {
        for (int y = 1; y <= environment.height(); y++) {
            for (int x = 1; x <= environment.width(); x++) {
                State s = new State(x, y);
                utilities.put(s, environment.reward(s) == 1 ? 1.0 : environment.reward(s) == -1 ? -1.0 : 0.0);
                if (!environment.isTerminal(s)) policy.put(s, Action.values()[(x + y) % 4]);
            }
        }
    }

    public int improveUntilStable() {
        int rounds = 0;
        boolean stable;
        do {
            evaluatePolicy();
            stable = true;
            for (State s : allStates()) {
                if (environment.isTerminal(s)) continue;
                Action best = bestAction(s);
                if (best != policy.get(s)) {
                    policy.put(s, best);
                    stable = false;
                }
            }
            rounds++;
        } while (!stable && rounds < 100);
        iterations += rounds;
        return rounds;
    }

    private void evaluatePolicy() {
        for (int k = 0; k < 2000; k++) {
            double delta = 0;
            Map<State, Double> updated = new HashMap<>(utilities);
            for (State s : allStates()) {
                if (environment.isTerminal(s)) continue;
                double value = environment.reward(s) + gamma * expectedUtility(s, policy.get(s));
                delta = Math.max(delta, Math.abs(value - utilities.get(s)));
                updated.put(s, value);
            }
            utilities.putAll(updated);
            if (delta < 1e-9) break;
        }
    }

    private Action bestAction(State s) {
        Action best = Action.UP;
        double bestValue = Double.NEGATIVE_INFINITY;
        for (Action a : Action.values()) {
            double value = expectedUtility(s, a);
            if (value > bestValue) { bestValue = value; best = a; }
        }
        return best;
    }

    private double expectedUtility(State s, Action a) {
        double sum = 0;
        for (StochasticEnvironment.Outcome o : environment.outcomes(s, a))
            sum += o.probability() * utilities.get(o.state());
        return sum;
    }

    private List<State> allStates() {
        List<State> states = new ArrayList<>();
        for (int y = 1; y <= environment.height(); y++)
            for (int x = 1; x <= environment.width(); x++)
                states.add(new State(x, y));
        return states;
    }

    public Action actionFor(State s) { return policy.getOrDefault(s, Action.UP); }
    public double utility(State s) { return utilities.getOrDefault(s, 0.0); }
    public int iterations() { return iterations; }
    public void reset() { utilities.clear(); policy.clear(); iterations = 0; initialize(); }
    public double gamma() { return gamma; }
}
