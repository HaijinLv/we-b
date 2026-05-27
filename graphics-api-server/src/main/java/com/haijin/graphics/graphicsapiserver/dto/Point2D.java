package com.haijin.graphics.graphicsapiserver.dto;

public class Point2D {

    private Integer x;
    private Integer y;

    public Point2D() {}

    public Point2D(Integer x, Integer y) {
        this.x = x;
        this.y = y;
    }

    public Integer getX() { return x; }
    public void setX(Integer x) { this.x = x; }
    public Integer getY() { return y; }
    public void setY(Integer y) { this.y = y; }
}
