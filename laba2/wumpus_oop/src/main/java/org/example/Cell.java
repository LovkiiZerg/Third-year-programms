package org.example;

public class Cell {
    public enum Type { EMPTY, PIT, WUMPUS, GOLD, START }

    private Type type;
    private boolean breeze, smell, glitter, bump, scream;

    public Cell(Type type) { this.type = type; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }

    public boolean hasBreeze() { return breeze; }
    public boolean hasSmell() { return smell; }
    public boolean hasGlitter() { return glitter; }
    public boolean hasBump() { return bump; }
    public boolean hasScream() { return scream; }

    public void setPercepts(boolean breeze, boolean smell, boolean glitter, boolean bump, boolean scream) {
        this.breeze = breeze;
        this.smell = smell;
        this.glitter = glitter;
        this.bump = bump;
        this.scream = scream;
    }
}
