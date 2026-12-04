package org.example;

public class Training implements Runnable {
    private final Maze maze;
    private final QLearning qLearning;
    private final int episodes;

    public Training(Maze maze, QLearning qLearning, int episodes) {
        this.maze = maze;
        this.qLearning = qLearning;
        this.episodes = episodes;
    }

    @Override
    public void run() {
        qLearning.train(maze, episodes);
    }
}