package com.haijin.graphics.graphicsapiserver.dto;

import java.util.ArrayList;
import java.util.List;

public class PointGroup {

    private String name;
    private List<Point2D> points = new ArrayList<>();

    public PointGroup() {}

    public PointGroup(String name, List<Point2D> points) {
        this.name = name;
        this.points = points;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public List<Point2D> getPoints() { return points; }
    public void setPoints(List<Point2D> points) { this.points = points; }
    public int getPointCount() { return points != null ? points.size() : 0; }
}
