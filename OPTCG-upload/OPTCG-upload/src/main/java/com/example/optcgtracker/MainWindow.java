package com.example.optcgtracker;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainWindow extends JFrame {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);

    private final TrackerService service;
    private final List<String> deckOptions;

    private final JTextField dateField = new JTextField(LocalDate.now().toString());
    private final JTextField nameField = new JTextField();
    private final List<JComboBox<String>> combos = new ArrayList<>();
    private final JLabel status = new JLabel(" ");

    private final ListTableModel model = new ListTableModel();
    private final JTable table = new JTable(model);
    private final JTextArea details = new JTextArea();

    private final PiePanel pie = new PiePanel();
    private final JPanel legend = new JPanel();
    private final JLabel chartInfo = new JLabel(" ");

    public MainWindow(TrackerService service, DeckCatalog catalog) {
        super("OPTCG Tracker");
        this.service = service;
        this.deckOptions = catalog.all();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(buildForm(), BorderLayout.WEST);

        JPanel center = new JPanel(new GridLayout(2, 1, 12, 12));
        center.add(buildChartPanel());
        center.add(buildListPanel());
        root.add(center, BorderLayout.CENTER);

        setContentPane(root);
        setSize(1150, 780);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
        reload();
    }

    private JPanel buildForm() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Add a top 6 list"),
                BorderFactory.createEmptyBorder(4, 8, 8, 8)));
        p.setPreferredSize(new Dimension(380, 100));

        p.add(label("Date (YYYY-MM-DD)"));
        p.add(left(dateField));
        p.add(label("Event (optional)"));
        p.add(left(nameField));

        for (int i = 1; i <= 6; i++) {
            p.add(label("Place " + i));
            JComboBox<String> combo = new JComboBox<>();
            combo.addItem("");
            deckOptions.forEach(combo::addItem);
            combo.setMaximumRowCount(20);
            combo.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                              boolean selected, boolean focus) {
                    Component c = super.getListCellRendererComponent(list, value, index, selected, focus);
                    if (value instanceof String s && s.isEmpty()) setText("Select deck…");
                    return c;
                }
            });
            combo.setPrototypeDisplayValue("ST12-001 Roronoa Zoro & Sanji - Blue/Green");
            combos.add(combo);
            p.add(left(combo));
        }

        p.add(Box.createVerticalStrut(12));
        JButton save = new JButton("Save list");
        save.addActionListener(e -> save());
        p.add(left(save));
        p.add(Box.createVerticalStrut(6));
        p.add(left(status));
        p.add(Box.createVerticalGlue());
        return p;
    }

    private JPanel buildChartPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createTitledBorder("Deck representation"));

        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        legend.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane legendScroll = new JScrollPane(legend);
        legendScroll.setBorder(BorderFactory.createEmptyBorder());

        JPanel both = new JPanel(new GridLayout(1, 2, 8, 8));
        both.add(pie);
        both.add(legendScroll);
        p.add(both, BorderLayout.CENTER);
        p.add(chartInfo, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildListPanel() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBorder(BorderFactory.createTitledBorder("All lists (newest first)"));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton all = new JButton("Chart all");
        JButton none = new JButton("Chart none");
        JButton del = new JButton("Delete selected");
        all.addActionListener(e -> { model.showAll(); refreshChart(); });
        none.addActionListener(e -> { model.hideAll(); refreshChart(); });
        del.addActionListener(e -> deleteSelected());
        buttons.add(all);
        buttons.add(none);
        buttons.add(del);
        p.add(buttons, BorderLayout.NORTH);

        table.setFillsViewportHeight(true);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(110);
        table.getColumnModel().getColumn(2).setPreferredWidth(200);
        table.getColumnModel().getColumn(3).setPreferredWidth(260);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showDetails();
        });
        p.add(new JScrollPane(table), BorderLayout.CENTER);

        details.setEditable(false);
        details.setRows(7);
        details.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        p.add(new JScrollPane(details), BorderLayout.SOUTH);
        return p;
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(8, 0, 2, 0));
        return l;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    private void save() {
        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException e) {
            status.setText("Date must look like 2026-01-31.");
            return;
        }
        List<String> decks = new ArrayList<>();
        for (JComboBox<String> c : combos) {
            String v = (String) c.getSelectedItem();
            if (v != null && !v.isBlank()) decks.add(v);
        }
        if (decks.isEmpty()) {
            status.setText("Select at least one deck.");
            return;
        }
        try {
            service.create(nameField.getText(), date, decks);
        } catch (IllegalArgumentException ex) {
            status.setText(ex.getMessage());
            return;
        }
        combos.forEach(c -> c.setSelectedIndex(0));
        nameField.setText("");
        status.setText("Saved.");
        reload();
    }

    private void deleteSelected() {
        int r = table.getSelectedRow();
        if (r < 0) {
            status.setText("Select a list in the table first.");
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Delete this list?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        service.delete(model.rows.get(r).getId());
        status.setText("Deleted.");
        reload();
    }

    private void reload() {
        model.setRows(service.lists());
        refreshChart();
        showDetails();
    }

    private void showDetails() {
        int r = table.getSelectedRow();
        if (r < 0 || r >= model.rows.size()) {
            details.setText("Select a list to see its placements.");
            return;
        }
        TournamentList l = model.rows.get(r);
        StringBuilder sb = new StringBuilder();
        String title = l.getName() == null || l.getName().isBlank() ? "Top 6" : l.getName();
        sb.append(title).append(" — ").append(l.getDate().format(DATE_FMT)).append("\n");
        for (int i = 0; i < l.getDecks().size(); i++) {
            sb.append(i + 1).append(". ").append(l.getDecks().get(i)).append("\n");
        }
        details.setText(sb.toString());
        details.setCaretPosition(0);
    }

    private void refreshChart() {
        List<Long> ids = model.visibleIds();
        chartInfo.setText(ids.size() + " of " + model.getRowCount() + " lists charted");
        legend.removeAll();
        if (ids.isEmpty()) {
            pie.setSlices(List.of(), 0);
            legend.add(new JLabel("Tick at least one list to see the chart."));
        } else {
            TrackerService.Stats st = service.stats(ids);
            List<ChartColors.Slice> slices = ChartColors.slices(st.decks());
            pie.setSlices(slices, st.totalEntries());
            for (ChartColors.Slice s : slices) {
                JLabel l = new JLabel(s.name() + "  —  " + s.count() + " · "
                        + String.format("%.1f%%", s.percent()), new SwatchIcon(s), SwingConstants.LEFT);
                l.setIconTextGap(8);
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
                l.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
                legend.add(l);
            }
        }
        legend.revalidate();
        legend.repaint();
    }

    private class ListTableModel extends AbstractTableModel {
        private List<TournamentList> rows = new ArrayList<>();
        private final Set<Long> hidden = new HashSet<>();
        private final String[] cols = {"Chart", "Date", "Event", "1st place"};

        void setRows(List<TournamentList> newRows) {
            rows = new ArrayList<>(newRows);
            Set<Long> ids = new HashSet<>();
            rows.forEach(r -> ids.add(r.getId()));
            hidden.retainAll(ids);
            fireTableDataChanged();
        }

        void showAll() {
            hidden.clear();
            fireTableDataChanged();
        }

        void hideAll() {
            rows.forEach(r -> hidden.add(r.getId()));
            fireTableDataChanged();
        }

        List<Long> visibleIds() {
            List<Long> ids = new ArrayList<>();
            for (TournamentList r : rows) if (!hidden.contains(r.getId())) ids.add(r.getId());
            return ids;
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public Class<?> getColumnClass(int c) { return c == 0 ? Boolean.class : String.class; }
        @Override public boolean isCellEditable(int r, int c) { return c == 0; }

        @Override
        public Object getValueAt(int r, int c) {
            TournamentList l = rows.get(r);
            return switch (c) {
                case 0 -> !hidden.contains(l.getId());
                case 1 -> l.getDate().format(DATE_FMT);
                case 2 -> l.getName() == null ? "" : l.getName();
                default -> l.getDecks().isEmpty() ? "" : l.getDecks().get(0);
            };
        }

        @Override
        public void setValueAt(Object v, int r, int c) {
            if (c != 0) return;
            Long id = rows.get(r).getId();
            if (Boolean.TRUE.equals(v)) hidden.remove(id); else hidden.add(id);
            fireTableCellUpdated(r, c);
            refreshChart();
        }
    }

    private static class PiePanel extends JPanel {
        private List<ChartColors.Slice> slices = List.of();
        private long total;

        void setSlices(List<ChartColors.Slice> slices, long total) {
            this.slices = slices;
            this.total = total;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (total == 0 || slices.isEmpty()) {
                String msg = "No data to chart";
                int w = g2.getFontMetrics().stringWidth(msg);
                g2.setColor(Color.GRAY);
                g2.drawString(msg, (getWidth() - w) / 2, getHeight() / 2);
                g2.dispose();
                return;
            }
            int size = Math.min(getWidth(), getHeight()) - 20;
            if (size < 20) { g2.dispose(); return; }
            int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;
            double start = 90;
            for (ChartColors.Slice s : slices) {
                double extent = -360.0 * s.count() / total;
                Arc2D arc = new Arc2D.Double(x, y, size, size, start, extent, Arc2D.PIE);
                g2.setPaint(ChartColors.paintFor(s, arc.getBounds2D()));
                g2.fill(arc);
                g2.setColor(getBackground());
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(arc);
                start += extent;
            }
            g2.dispose();
        }
    }

    private record SwatchIcon(ChartColors.Slice slice) implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(ChartColors.paintFor(slice, new Rectangle2D.Double(x, y, 14, 14)));
            g2.fillRect(x, y, 14, 14);
            g2.dispose();
        }

        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
    }
}
