package com.example.optcgtracker;

import java.awt.Color;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ChartColors {

    record Slice(String name, long count, double percent, Color[] cols) {}

    private static final Map<String, Color> BASE = Map.of(
            "Red", new Color(0xD9363E),
            "Green", new Color(0x2F9E5B),
            "Blue", new Color(0x2F7FD1),
            "Purple", new Color(0x8A4FC7),
            "Black", new Color(0x333333),
            "Yellow", new Color(0xE8B923));
    private static final Color UNKNOWN = new Color(0x8A8A8A);
    private static final double[] SHADE = {0, 0.28, -0.22, 0.5, -0.38, 0.65, -0.5, 0.78};

    private ChartColors() {}

    static List<Slice> slices(List<TrackerService.DeckCount> decks) {
        Map<String, Integer> seen = new HashMap<>();
        List<Slice> out = new ArrayList<>();
        for (TrackerService.DeckCount d : decks) {
            Color[] base = colorsOf(d.deck());
            String key = Arrays.toString(base);
            int k = seen.merge(key, 1, Integer::sum) - 1;
            double f = SHADE[k % SHADE.length];
            Color[] shaded = new Color[base.length];
            for (int i = 0; i < base.length; i++) shaded[i] = mix(base[i], f);
            out.add(new Slice(d.deck(), d.count(), d.percent(), shaded));
        }
        return out;
    }

    private static Color[] colorsOf(String deck) {
        int i = deck.lastIndexOf(" - ");
        if (i < 0) return new Color[]{UNKNOWN};
        List<Color> cs = new ArrayList<>();
        for (String part : deck.substring(i + 3).split("/")) {
            Color c = BASE.get(part.trim());
            if (c != null) cs.add(c);
        }
        return cs.isEmpty() ? new Color[]{UNKNOWN} : cs.toArray(new Color[0]);
    }

    private static Color mix(Color c, double f) {
        int target = f < 0 ? 0 : 255;
        double a = Math.abs(f);
        return new Color(
                (int) Math.round(c.getRed() + (target - c.getRed()) * a),
                (int) Math.round(c.getGreen() + (target - c.getGreen()) * a),
                (int) Math.round(c.getBlue() + (target - c.getBlue()) * a));
    }

    static Paint paintFor(Slice s, Rectangle2D b) {
        if (s.cols().length == 1 || b.getWidth() + b.getHeight() < 2) return s.cols()[0];
        Color c0 = s.cols()[0], c1 = s.cols()[1];
        return new LinearGradientPaint(
                new Point2D.Double(b.getMinX(), b.getMinY()),
                new Point2D.Double(b.getMaxX(), b.getMaxY()),
                new float[]{0f, 0.4999f, 0.5f, 1f},
                new Color[]{c0, c0, c1, c1});
    }
}
