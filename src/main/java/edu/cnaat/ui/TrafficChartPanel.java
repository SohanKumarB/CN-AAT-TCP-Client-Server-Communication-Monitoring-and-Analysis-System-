package edu.cnaat.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("serial")
final class TrafficChartPanel extends JPanel {
    private static final int MAX_SAMPLES = 90;
    private final ArrayDeque<Sample> samples = new ArrayDeque<>();
    private long received;
    private long sent;

    TrafficChartPanel() {
        setBackground(DashboardTheme.SURFACE);
        setOpaque(true);
        setPreferredSize(new java.awt.Dimension(500, 160));
        setMinimumSize(new java.awt.Dimension(260, 145));
    }

    void addSample(long receivedBytes, long sentBytes) {
        received = receivedBytes;
        sent = sentBytes;
        samples.addLast(new Sample(receivedBytes, sentBytes));
        while (samples.size() > MAX_SAMPLES) {
            samples.removeFirst();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int left = 58;
        int right = getWidth() - 18;
        int top = 14;
        int bottom = getHeight() - 30;
        int plotWidth = Math.max(1, right - left);
        int plotHeight = Math.max(1, bottom - top);

        g.setFont(DashboardTheme.font(11, Font.PLAIN));
        g.setColor(DashboardTheme.FAINT);
        long maximum = Math.max(1, Math.max(received, sent));
        for (int i = 0; i <= 3; i++) {
            int y = top + (plotHeight * i / 3);
            long tick = maximum * (3 - i) / 3;
            g.setColor(DashboardTheme.BORDER);
            g.drawLine(left, y, right, y);
            g.setColor(DashboardTheme.FAINT);
            g.drawString(formatBytes(tick), 2, y + 4);
        }

        List<Sample> points = new ArrayList<>(samples);
        drawSeries(g, points, left, top, plotWidth, plotHeight, maximum, true,
                DashboardTheme.BLUE);
        drawSeries(g, points, left, top, plotWidth, plotHeight, maximum, false,
                DashboardTheme.TEAL);

        int legendY = getHeight() - 9;
        g.setFont(DashboardTheme.font(11, Font.PLAIN));
        g.setColor(DashboardTheme.BLUE);
        g.fillOval(left, legendY - 8, 7, 7);
        g.setColor(DashboardTheme.MUTED);
        g.drawString("Received", left + 12, legendY - 1);
        int sentX = left + 92;
        g.setColor(DashboardTheme.TEAL);
        g.fillOval(sentX, legendY - 8, 7, 7);
        g.setColor(DashboardTheme.MUTED);
        g.drawString("Delivered", sentX + 12, legendY - 1);
        g.dispose();
    }

    private static void drawSeries(
            Graphics2D g,
            List<Sample> points,
            int left,
            int top,
            int width,
            int height,
            long maximum,
            boolean inbound,
            Color color) {
        if (points.isEmpty()) {
            return;
        }
        Path2D path = new Path2D.Double();
        for (int i = 0; i < points.size(); i++) {
            Sample sample = points.get(i);
            long value = inbound ? sample.received : sample.sent;
            int x = left + (points.size() == 1
                    ? width
                    : (int) ((long) width * i / (points.size() - 1)));
            int y = top + height - (int) ((double) value / maximum * height);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        g.setColor(color);
        g.setStroke(new BasicStroke(2f));
        g.draw(path);
    }

    private static String formatBytes(long bytes) {
        if (bytes >= 1_000_000) {
            return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1_000_000.0);
        }
        if (bytes >= 1_000) {
            return String.format(java.util.Locale.ROOT, "%.1f kB", bytes / 1_000.0);
        }
        return bytes + " B";
    }

    private record Sample(long received, long sent) {
    }
}
