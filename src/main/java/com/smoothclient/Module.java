package com.smoothclient;

/** One toggleable feature. x and y are 0..1 so layouts survive window resizing. */
public class Module {
    public String name;
    public boolean enabled = true;
    public boolean background = true;
    public float x, y, scale = 1f;

    public Module(String name, float x, float y) {
        this.name = name;
        this.x = x;
        this.y = y;
    }
}
