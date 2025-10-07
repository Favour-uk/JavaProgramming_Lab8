package org.favour.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;

public class Coordinates implements Serializable {
    private long x;
    private long y;

    // No-arg constructor for Jackson deserialization
    public Coordinates() {}

    @JsonCreator
    public Coordinates(@JsonProperty("x") long x, @JsonProperty("y") long y) {
        this.x = x;
        this.y = y;
    }
    public long getX() { return x; }
    public long getY() { return y; }

    // Setters for Jackson
    public void setX(long x) { this.x = x; }
    public void setY(long y) { this.y = y; }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}