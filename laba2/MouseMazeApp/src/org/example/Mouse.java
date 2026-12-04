package org.example;

import java.util.ArrayList;
import java.util.List;

public class Mouse {
    private int x;
    private int y;

    public Mouse(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void move(Action action) {
        x += action.getDx();
        y += action.getDy();
    }

    public List<Action> legalActions(Maze maze) {
        List<Action> actions = new ArrayList<>();

        for (Action action : Action.values()) {
            int nx = x + action.getDx();
            int ny = y + action.getDy();

            if (maze.isInside(nx, ny)
                    && maze.getCell(nx, ny) != Cell.WALL) {
                actions.add(action);
            }
        }

        return actions;
    }
}