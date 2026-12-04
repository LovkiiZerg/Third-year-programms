package org.example;

import java.util.ArrayList;
import java.util.List;

public class Hunter {

    public enum Direction {
        NORTH(0, -1, "Север"),
        EAST(1, 0, "Восток"),
        SOUTH(0, 1, "Юг"),
        WEST(-1, 0, "Запад");

        final int dx;
        final int dy;
        final String title;

        Direction(int dx, int dy, String title) {
            this.dx = dx;
            this.dy = dy;
            this.title = title;
        }

        public String getTitle() {
            return title;
        }

        Direction left() {
            return values()[(ordinal() + 3) % 4];
        }

        Direction right() {
            return values()[(ordinal() + 1) % 4];
        }
    }

    private final World world;

    private int x;
    private int y;

    private Direction direction = Direction.EAST;

    private boolean alive = true;
    private boolean arrowAvailable = true;
    private boolean wumpusKilled;
    private boolean goldTaken;

    private boolean bump;
    private boolean scream;

    private final List<int[]> path = new ArrayList<>();

    public Hunter(World world) {
        if (world == null) {
            throw new IllegalArgumentException("World не должен быть null.");
        }

        this.world = world;
        reset();
    }

    public void reset() {
        x = world.getHunterX();
        y = world.getHunterY();

        direction = Direction.EAST;

        alive = true;
        arrowAvailable = true;
        wumpusKilled = false;
        goldTaken = false;

        bump = false;
        scream = false;

        path.clear();
        path.add(new int[]{x, y});

        observe();
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Direction getDirection() {
        return direction;
    }

    public boolean isAlive() {
        return alive;
    }

    public boolean hasArrow() {
        return arrowAvailable;
    }

    public boolean hasKilledWumpus() {
        return wumpusKilled;
    }

    public boolean hasGold() {
        return goldTaken;
    }

    public boolean hasWon() {
        return alive && wumpusKilled && goldTaken;
    }

    public boolean isFinished() {
        return hasWon() || !alive;
    }

    public List<int[]> getPath() {
        List<int[]> copy = new ArrayList<>();

        for (int[] point : path) {
            copy.add(point.clone());
        }

        return copy;
    }

    public boolean hadBump() {
        return bump;
    }

    public boolean heardScream() {
        return scream;
    }

    public boolean smellsWumpus() {
        return world.getCell(x, y).hasSmell();
    }

    public void observe() {
        world.updatePercepts(x, y, bump, scream);
    }

    public void execute(Action action) {
        if (action == null || isFinished()) {
            return;
        }

        bump = false;
        scream = false;

        switch (action) {
            case TURN_LEFT:
                direction = direction.left();
                break;

            case TURN_RIGHT:
                direction = direction.right();
                break;

            case FORWARD:
                moveForward();
                break;

            case SHOOT:
                shoot();
                break;

            case TAKE_GOLD:
                takeGold();
                break;
        }

        observe();
    }

    private void moveForward() {
        int nx = x + direction.dx;
        int ny = y + direction.dy;

        if (!world.inBounds(nx, ny)) {
            bump = true;
            return;
        }

        x = nx;
        y = ny;

        path.add(new int[]{x, y});

        if (world.hasPit(x, y) || world.hasWumpus(x, y)) {
            alive = false;
        }
    }

    private void shoot() {
        if (!arrowAvailable) {
            return;
        }

        if (!smellsWumpus()) {
            return;
        }

        arrowAvailable = false;

        int sx = x + direction.dx;
        int sy = y + direction.dy;

        if (world.inBounds(sx, sy) && world.hasWumpus(sx, sy)) {
            world.killWumpus();
            wumpusKilled = true;
            scream = true;
        }
    }

    private void takeGold() {
        if (!wumpusKilled || goldTaken) {
            return;
        }

        if (world.hasGold(x, y)) {
            goldTaken = true;
            world.takeGold(x, y);
        }
    }

    public String getStatusText() {
        return "Охотник: " + (alive ? "ЖИВ" : "МЁРТВ")
                + "   Направление: " + direction.getTitle()
                + "   Стрела: " + (arrowAvailable ? "НЕ ВЫПУЩЕНА" : "ВЫПУЩЕНА")
                + "   Запах: " + (smellsWumpus() ? "ЕСТЬ" : "НЕТ")
                + "   Вампус: " + (wumpusKilled ? "МЁРТВ" : "ЖИВ")
                + "   Золото: " + (goldTaken ? "ВЗЯТО" : "НЕ ВЗЯТО");
    }
}