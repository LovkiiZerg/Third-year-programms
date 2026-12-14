package org.example;

public enum Action {
    UP("↑"), RIGHT("→"), DOWN("↓"), LEFT("←");
    private final String symbol;
    Action(String symbol) { this.symbol = symbol; }
    public String symbol() { return symbol; }
    public Action left() {
        return switch (this) { case UP -> LEFT; case LEFT -> DOWN; case DOWN -> RIGHT; case RIGHT -> UP; };
    }
    public Action right() {
        return switch (this) { case UP -> RIGHT; case RIGHT -> DOWN; case DOWN -> LEFT; case LEFT -> UP; };
    }
}
