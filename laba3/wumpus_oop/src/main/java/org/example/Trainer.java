
package org.example;

import java.util.List;

public class Trainer {

    private final Training training;

    public Trainer(World world, QLearning q) {

        if (world == null) {
            throw new IllegalArgumentException("Мир не должен быть null.");
        }

        if (q == null) {
            throw new IllegalArgumentException("QLearning не должен быть null.");
        }

        training = new Training(world, q);
    }

    public void train(int episodes) {

        if (episodes <= 0) {
            throw new IllegalArgumentException(
                    "Количество эпизодов должно быть больше нуля."
            );
        }

        training.runEpisodes(episodes);
    }

    public List<Action> getPlan() {
        return training.getPlan();
    }
}
