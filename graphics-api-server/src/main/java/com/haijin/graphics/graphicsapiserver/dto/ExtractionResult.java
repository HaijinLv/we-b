package com.haijin.graphics.graphicsapiserver.dto;

import java.util.ArrayList;
import java.util.List;

public class ExtractionResult {

    private String format;
    private List<PointGroup> groups = new ArrayList<>();
    private Integer totalPoints;

    public ExtractionResult() {}

    public ExtractionResult(String format, List<PointGroup> groups) {
        this.format = format;
        this.groups = groups;
        calculateTotal();
    }

    public void calculateTotal() {
        int sum = 0;
        if (groups != null) {
            for (PointGroup g : groups) {
                if (g.getPoints() != null) {
                    sum += g.getPoints().size();
                }
            }
        }
        this.totalPoints = sum;
    }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public List<PointGroup> getGroups() { return groups; }
    public void setGroups(List<PointGroup> groups) { this.groups = groups; }
    public Integer getTotalPoints() { return totalPoints; }
    public void setTotalPoints(Integer totalPoints) { this.totalPoints = totalPoints; }
}
