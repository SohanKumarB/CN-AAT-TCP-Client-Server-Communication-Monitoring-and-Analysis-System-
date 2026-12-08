package edu.cnaat.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Font;

public final class DashboardTheme {
    static final Color GROUND = new Color(17, 18, 20);
    static final Color SURFACE = new Color(25, 27, 30);
    static final Color RAISED = new Color(33, 36, 40);
    static final Color BORDER = new Color(54, 58, 64);
    static final Color TEXT = new Color(237, 239, 242);
    static final Color MUTED = new Color(180, 185, 192);
    static final Color FAINT = new Color(150, 157, 166);
    static final Color BLUE = new Color(83, 163, 255);
    static final Color TEAL = new Color(75, 204, 184);
    static final Color GREEN = new Color(94, 201, 140);
    static final Color RED = new Color(244, 115, 115);

    private DashboardTheme() {
    }

    static Font font(int size, int weight) {
        return new Font("Segoe UI", weight, size);
    }

    static void configureTable(JTable table) {
        table.setBackground(SURFACE);
        table.setForeground(TEXT);
        table.setGridColor(BORDER);
        table.setSelectionBackground(new Color(43, 61, 80));
        table.setSelectionForeground(TEXT);
        table.setRowHeight(31);
        table.setFont(font(13, Font.PLAIN));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        JTableHeader header = table.getTableHeader();
        header.setBackground(RAISED);
        header.setForeground(MUTED);
        header.setFont(font(12, Font.BOLD));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
    }

    static void configureField(JTextField field) {
        field.setBackground(SURFACE);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setSelectionColor(new Color(43, 61, 80));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)));
        field.setFont(font(14, Font.PLAIN));
    }

    static void configureButton(JButton button, boolean primary) {
        button.setFont(font(13, Font.BOLD));
        button.setForeground(primary ? GROUND : TEXT);
        button.setBackground(primary ? BLUE : RAISED);
        button.setOpaque(true);
        button.setFocusPainted(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? BLUE : BORDER),
                BorderFactory.createEmptyBorder(7, 13, 7, 13)));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    static Border panelBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public static void installDefaults() {
        UIManager.put("ToolTip.background", RAISED);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.font", font(12, Font.PLAIN));
        UIManager.put("OptionPane.background", GROUND);
        UIManager.put("Panel.background", GROUND);
    }
}
