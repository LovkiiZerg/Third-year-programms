
package org.example;

public class Percepts {
    private final boolean stench;
    private final boolean breeze;
    private final boolean glitter;
    private final boolean bump;
    private final boolean scream;

    public Percepts(boolean stench, boolean breeze, boolean glitter,
                    boolean bump, boolean scream) {
        this.stench = stench;
        this.breeze = breeze;
        this.glitter = glitter;
        this.bump = bump;
        this.scream = scream;
    }

    public boolean hasStench() {
        return stench;
    }

    public boolean hasBreeze() {
        return breeze;
    }

    public boolean hasGlitter() {
        return glitter;
    }

    public boolean hasBump() {
        return bump;
    }

    public boolean hasScream() {
        return scream;
    }
}
