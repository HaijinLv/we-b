package com.haijin.graphics.graphicsapiserver.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.haijin.graphics.graphicsapiserver.dto.ExtractionResult;
import com.haijin.graphics.graphicsapiserver.dto.Point2D;
import com.haijin.graphics.graphicsapiserver.dto.PointGroup;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CoordinateExtractionService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Pattern BRACE_PATTERN = Pattern.compile("\\{\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*\\}");

    public ExtractionResult extractFromFile(File file, String fileType) throws Exception {
        switch (fileType.toLowerCase()) {
            case "svg": return parseSvg(file);
            case "json": return parseJson(file);
            case "csv": return parseCsv(file);
            case "txt": return parseTxt(file);
            default:
                throw new IllegalArgumentException("不支持的文件格式: " + fileType);
        }
    }

    // ==================== SVG Parser ====================

    private ExtractionResult parseSvg(File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        // 允许 DOCTYPE 但不加载外部 DTD，避免网络请求
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setExpandEntityReferences(false);

        javax.xml.parsers.DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setEntityResolver((publicId, systemId) -> {
            // 跳过外部 DTD 加载，返回空流
            return new org.xml.sax.InputSource(new java.io.StringReader(""));
        });
        Document doc = builder.parse(file);
        List<PointGroup> groups = new ArrayList<>();
        int[] counters = new int[6]; // polygon, polyline, line, rect, circle, path

        NodeList allElements = doc.getElementsByTagName("*");
        for (int i = 0; i < allElements.getLength(); i++) {
            Element el = (Element) allElements.item(i);
            String tag = el.getTagName().toLowerCase();
            PointGroup group = null;

            switch (tag) {
                case "polygon":
                case "polyline":
                    group = parsePointsAttribute(el, tag, ++counters[tag.equals("polygon") ? 0 : 1]);
                    break;
                case "line":
                    group = parseLineElement(el, ++counters[2]);
                    break;
                case "rect":
                    group = parseRectElement(el, ++counters[3]);
                    break;
                case "circle":
                    group = parseCircleElement(el, ++counters[4]);
                    break;
                case "path":
                    group = parsePathElement(el, ++counters[5]);
                    break;
            }

            if (group != null && !group.getPoints().isEmpty()) {
                groups.add(group);
            }
        }

        ExtractionResult result = new ExtractionResult("SVG", groups);
        result.calculateTotal();
        return result;
    }

    private PointGroup parsePointsAttribute(Element el, String tag, int idx) {
        String pointsStr = el.getAttribute("points").trim();
        if (pointsStr.isEmpty()) return null;

        List<Point2D> points = new ArrayList<>();
        String[] tokens = pointsStr.split("[\\s,]+");
        for (int i = 0; i + 1 < tokens.length; i += 2) {
            try {
                int x = (int) Math.round(Double.parseDouble(tokens[i]));
                int y = (int) Math.round(Double.parseDouble(tokens[i + 1]));
                points.add(new Point2D(x, y));
            } catch (NumberFormatException ignored) {}
        }
        return new PointGroup(tag + "_" + idx, points);
    }

    private PointGroup parseLineElement(Element el, int idx) {
        try {
            int x1 = (int) Math.round(Double.parseDouble(el.getAttribute("x1")));
            int y1 = (int) Math.round(Double.parseDouble(el.getAttribute("y1")));
            int x2 = (int) Math.round(Double.parseDouble(el.getAttribute("x2")));
            int y2 = (int) Math.round(Double.parseDouble(el.getAttribute("y2")));
            List<Point2D> points = new ArrayList<>();
            points.add(new Point2D(x1, y1));
            points.add(new Point2D(x2, y2));
            return new PointGroup("line_" + idx, points);
        } catch (NumberFormatException e) { return null; }
    }

    private PointGroup parseRectElement(Element el, int idx) {
        try {
            int x = (int) Math.round(Double.parseDouble(el.getAttribute("x")));
            int y = (int) Math.round(Double.parseDouble(el.getAttribute("y")));
            int w = (int) Math.round(Double.parseDouble(el.getAttribute("width")));
            int h = (int) Math.round(Double.parseDouble(el.getAttribute("height")));
            List<Point2D> points = new ArrayList<>();
            points.add(new Point2D(x, y));
            points.add(new Point2D(x + w, y));
            points.add(new Point2D(x + w, y + h));
            points.add(new Point2D(x, y + h));
            return new PointGroup("rect_" + idx, points);
        } catch (NumberFormatException e) { return null; }
    }

    private PointGroup parseCircleElement(Element el, int idx) {
        try {
            double cx = Double.parseDouble(el.getAttribute("cx"));
            double cy = Double.parseDouble(el.getAttribute("cy"));
            double r = Double.parseDouble(el.getAttribute("r"));
            List<Point2D> points = new ArrayList<>();
            int segments = 24;
            for (int i = 0; i < segments; i++) {
                double angle = 2.0 * Math.PI * i / segments;
                int px = (int) Math.round(cx + r * Math.cos(angle));
                int py = (int) Math.round(cy + r * Math.sin(angle));
                points.add(new Point2D(px, py));
            }
            return new PointGroup("circle_" + idx, points);
        } catch (NumberFormatException e) { return null; }
    }

    private PointGroup parsePathElement(Element el, int pathIdx) {
        String d = el.getAttribute("d").trim();
        if (d.isEmpty()) return null;

        List<Point2D> allPoints = new ArrayList<>();
        double cx = 0, cy = 0, sx = 0, sy = 0;

        // Split on command letters, keep the letter with the numbers
        String[] parts = d.replaceAll("([MmZzLlHhVvCcSsQqTtAa])", "|$1").split("\\|");
        for (String part : parts) {
            if (part.isEmpty()) continue;
            char cmd = part.charAt(0);
            String nums = part.substring(1).trim();
            double[] arr = parseNumbers(nums);

            switch (cmd) {
                case 'M': // absolute moveto
                    for (int i = 0; i + 1 < arr.length; i += 2) {
                        cx = arr[i]; cy = arr[i + 1];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                        sx = cx; sy = cy;
                    }
                    break;
                case 'm': // relative moveto
                    for (int i = 0; i + 1 < arr.length; i += 2) {
                        cx += arr[i]; cy += arr[i + 1];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                        sx = cx; sy = cy;
                    }
                    break;
                case 'L': // absolute lineto
                    for (int i = 0; i + 1 < arr.length; i += 2) {
                        cx = arr[i]; cy = arr[i + 1];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'l': // relative lineto
                    for (int i = 0; i + 1 < arr.length; i += 2) {
                        cx += arr[i]; cy += arr[i + 1];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'H':
                    for (int i = 0; i < arr.length; i++) {
                        cx = arr[i];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'h':
                    for (int i = 0; i < arr.length; i++) {
                        cx += arr[i];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'V':
                    for (int i = 0; i < arr.length; i++) {
                        cy = arr[i];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'v':
                    for (int i = 0; i < arr.length; i++) {
                        cy += arr[i];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'C': // absolute cubic bezier
                    for (int i = 0; i + 5 < arr.length; i += 6) {
                        allPoints.add(new Point2D((int) Math.round(arr[i]), (int) Math.round(arr[i+1])));
                        allPoints.add(new Point2D((int) Math.round(arr[i+2]), (int) Math.round(arr[i+3])));
                        cx = arr[i+4]; cy = arr[i+5];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'c':
                    for (int i = 0; i + 5 < arr.length; i += 6) {
                        allPoints.add(new Point2D((int) Math.round(cx + arr[i]), (int) Math.round(cy + arr[i+1])));
                        allPoints.add(new Point2D((int) Math.round(cx + arr[i+2]), (int) Math.round(cy + arr[i+3])));
                        cx += arr[i+4]; cy += arr[i+5];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'Q': // absolute quadratic bezier
                    for (int i = 0; i + 3 < arr.length; i += 4) {
                        allPoints.add(new Point2D((int) Math.round(arr[i]), (int) Math.round(arr[i+1])));
                        cx = arr[i+2]; cy = arr[i+3];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'q':
                    for (int i = 0; i + 3 < arr.length; i += 4) {
                        allPoints.add(new Point2D((int) Math.round(cx + arr[i]), (int) Math.round(cy + arr[i+1])));
                        cx += arr[i+2]; cy += arr[i+3];
                        allPoints.add(new Point2D((int) Math.round(cx), (int) Math.round(cy)));
                    }
                    break;
                case 'Z':
                case 'z':
                    cx = sx; cy = sy;
                    break;
            }
        }

        if (allPoints.isEmpty()) return null;
        return new PointGroup("path_" + pathIdx, allPoints);
    }

    private double[] parseNumbers(String s) {
        String[] tokens = s.trim().split("[\\s,]+");
        double[] result = new double[tokens.length];
        int count = 0;
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            try {
                result[count++] = Double.parseDouble(token);
            } catch (NumberFormatException ignored) {}
        }
        double[] trimmed = new double[count];
        System.arraycopy(result, 0, trimmed, 0, count);
        return trimmed;
    }

    // ==================== JSON Parser ====================

    private ExtractionResult parseJson(File file) throws Exception {
        JsonNode root = objectMapper.readTree(file);
        List<PointGroup> groups = new ArrayList<>();

        if (root.isArray()) {
            if (root.size() > 0 && root.get(0).has("x") && root.get(0).has("y")) {
                // [{x,y}, {x,y}, ...]
                List<Point2D> points = new ArrayList<>();
                for (JsonNode node : root) {
                    int x = node.get("x").asInt();
                    int y = node.get("y").asInt();
                    points.add(new Point2D(x, y));
                }
                groups.add(new PointGroup("json_group_1", points));
            } else if (root.size() > 0 && root.get(0).isArray()) {
                // [[{x,y},...], [{x,y},...]]
                for (int i = 0; i < root.size(); i++) {
                    JsonNode arr = root.get(i);
                    List<Point2D> points = new ArrayList<>();
                    for (JsonNode node : arr) {
                        int x = node.get("x").asInt();
                        int y = node.get("y").asInt();
                        points.add(new Point2D(x, y));
                    }
                    if (!points.isEmpty()) {
                        groups.add(new PointGroup("json_group_" + (i + 1), points));
                    }
                }
            } else if (root.size() > 0 && root.get(0).isArray() && root.get(0).size() >= 2 && root.get(0).get(0).isNumber()) {
                // [[x,y], [x,y], ...]
                List<Point2D> points = new ArrayList<>();
                for (JsonNode node : root) {
                    int x = node.get(0).asInt();
                    int y = node.get(1).asInt();
                    points.add(new Point2D(x, y));
                }
                groups.add(new PointGroup("json_group_1", points));
            }
        } else if (root.isObject()) {
            root.fields().forEachRemaining(entry -> {
                JsonNode value = entry.getValue();
                if (value.isArray()) {
                    List<Point2D> points = new ArrayList<>();
                    for (JsonNode node : value) {
                        if (node.has("x") && node.has("y")) {
                            points.add(new Point2D(node.get("x").asInt(), node.get("y").asInt()));
                        } else if (node.isArray() && node.size() >= 2) {
                            points.add(new Point2D(node.get(0).asInt(), node.get(1).asInt()));
                        }
                    }
                    if (!points.isEmpty()) {
                        groups.add(new PointGroup(entry.getKey(), points));
                    }
                }
            });
        }

        ExtractionResult result = new ExtractionResult("JSON", groups);
        result.calculateTotal();
        return result;
    }

    // ==================== CSV Parser ====================

    private ExtractionResult parseCsv(File file) throws Exception {
        List<String> lines = Files.readAllLines(file.toPath());
        List<Point2D> points = new ArrayList<>();

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            if (line.contains("{") && line.contains("}")) {
                // Treat as brace format
                Matcher m = BRACE_PATTERN.matcher(line);
                while (m.find()) {
                    points.add(new Point2D(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))));
                }
                continue;
            }

            String[] cols = line.split(",");
            if (cols.length >= 2) {
                try {
                    int x = (int) Math.round(Double.parseDouble(cols[0].trim()));
                    int y = (int) Math.round(Double.parseDouble(cols[1].trim()));
                    points.add(new Point2D(x, y));
                } catch (NumberFormatException e) {
                    // skip header row
                }
            }
        }

        List<PointGroup> groups = new ArrayList<>();
        if (!points.isEmpty()) {
            groups.add(new PointGroup("csv_group_1", points));
        }
        ExtractionResult result = new ExtractionResult("CSV", groups);
        result.calculateTotal();
        return result;
    }

    // ==================== TXT Parser ====================

    private ExtractionResult parseTxt(File file) throws Exception {
        String content = new String(Files.readAllBytes(file.toPath()));
        List<PointGroup> groups = new ArrayList<>();

        // Split by --- for groups
        String[] blocks = content.split("---");
        int groupNum = 0;

        for (String block : blocks) {
            if (block.trim().isEmpty()) continue;
            Matcher m = BRACE_PATTERN.matcher(block);
            List<Point2D> points = new ArrayList<>();
            while (m.find()) {
                points.add(new Point2D(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))));
            }
            if (!points.isEmpty()) {
                groupNum++;
                groups.add(new PointGroup("txt_group_" + groupNum, points));
            }
        }

        ExtractionResult result = new ExtractionResult("TXT", groups);
        result.calculateTotal();
        return result;
    }
}
