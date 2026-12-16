package io.lumacode;

import javax.swing.*;
import static io.lumacode.GlassSurface.Material.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.text.*;
import javax.swing.tree.*;
import javax.swing.undo.UndoManager;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.List;
import java.util.*;
import java.util.regex.*;

/**
 * LumaCode - a dependency-free, review-focused code editor.
 * Built only with the Java desktop modules to keep startup and distribution small.
 */
@SuppressWarnings("serial")
public final class LumaCode {
    private static final Color BG = new Color(0x10141C);
    private static final Color PANEL = new Color(0x171D27);
    private static final Color PANEL_2 = new Color(0x202936);
    private static final Color BORDER = new Color(0x303B49);
    private static final Color TEXT = new Color(0xE6ECF5);
    private static final Color MUTED = new Color(0xABB9CB);
    private static final Color ACCENT = new Color(0x62DFC6);
    private static final Color ACCENT_BLUE = new Color(0x72A7FF);
    private static final Font UI_FONT = japaneseFont(15, "Yu Gothic UI", "BIZ UDPGothic", "Meiryo UI", Font.DIALOG);
    private static final Font COMMAND_FONT = japaneseFont(15, "Yu Gothic UI Semibold", UI_FONT.getName());
    private static final Font LABEL_FONT = UI_FONT.deriveFont(14f);
    private static final Font SMALL_FONT = UI_FONT.deriveFont(13f);
    private static final Font CODE_FONT = codeFont();
    private static final Font JAPANESE_CODE_FONT = japaneseFont(16, "BIZ UDGothic", "MS Gothic", Font.MONOSPACED);
    private static final Color RIM = new Color(0x415265);
    private static final Color HOVER = new Color(255, 255, 255, 34);
    private static final Color PRESSED = new Color(4, 14, 29, 120);
    private static Image cachedAppIcon;

    // Unknown physical names resolve to Dialog. Check the actual family and Japanese coverage.
    private static Font japaneseFont(int size, String... names) {
        for (String name : names) {
            Font font = new Font(name, Font.PLAIN, size);
            if (font.getFamily(Locale.ENGLISH).equalsIgnoreCase(name) && font.canDisplayUpTo("新規 あア漢字") < 0)
                return font;
        }
        return new Font(names[names.length - 1], Font.PLAIN, size);
    }

    private static Font codeFont() {
        for (String name : new String[]{"Cascadia Mono", "Ubuntu Mono", "Consolas"}) {
            Font font = new Font(name, Font.PLAIN, 14);
            if (font.getFamily(Locale.ENGLISH).equalsIgnoreCase(name)) return font;
        }
        return new Font(Font.MONOSPACED, Font.PLAIN, 14);
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.JAPAN);
        // Avoid initializing Direct3D for the editor's lightweight 2D controls.
        if (System.getProperty("sun.java2d.d3d") == null) System.setProperty("sun.java2d.d3d", "false");
        SwingUtilities.invokeLater(() -> {
            installTheme();
            MainWindow window = new MainWindow();
            if (args.length == 0) window.newDocument();
            window.setVisible(true);
            if (args.length > 0) {
                for (String arg : args) window.openPath(Path.of(arg));
                if (window.current() == null) window.newDocument();
            }
            SwingUtilities.invokeLater(() -> {
                window.installDropTarget();
                window.registerWithWindows();
            });
        });
    }

    private static void installTheme() {
        UIManager.put(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        UIManager.put("Panel.background", BG);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Label.font", UI_FONT);
        UIManager.put("Button.font", UI_FONT);
        UIManager.put("Button.background", PANEL_2);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("Button.border", new CompoundBorder(new LineBorder(BORDER), new EmptyBorder(6, 11, 6, 11)));
        UIManager.put("Button.focusPainted", true);
        UIManager.put("TextField.font", UI_FONT);
        UIManager.put("TextField.background", new Color(0x0D1420));
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", ACCENT);
        UIManager.put("TextField.border", new CompoundBorder(new LineBorder(BORDER), new EmptyBorder(6, 8, 6, 8)));
        UIManager.put("TabbedPane.background", PANEL);
        UIManager.put("TabbedPane.foreground", MUTED);
        UIManager.put("TabbedPane.selected", BG);
        UIManager.put("TabbedPane.focus", BG);
        UIManager.put("TabbedPane.contentBorderInsets", new Insets(0, 0, 0, 0));
        UIManager.put("Tree.background", PANEL);
        UIManager.put("Tree.foreground", TEXT);
        UIManager.put("Tree.hash", BORDER);
        UIManager.put("Tree.line", BORDER);
        UIManager.put("Tree.expandedIcon", Glyph.EXPANDED);
        UIManager.put("Tree.collapsedIcon", Glyph.RIGHT);
        UIManager.put("ToolTip.font", SMALL_FONT);
        UIManager.put("ToolTip.background", PANEL_2);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.border", new LineBorder(BORDER));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("OptionPane.messageFont", UI_FONT);
        UIManager.put("OptionPane.buttonFont", UI_FONT);
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.yesButtonText", "はい");
        UIManager.put("OptionPane.noButtonText", "いいえ");
        UIManager.put("OptionPane.cancelButtonText", "キャンセル");
        UIManager.put("OptionPane.okButtonText", "OK");
        ToolTipManager.sharedInstance().setInitialDelay(350);
    }

    private static void styleScrollPane(JScrollPane scroll) {
        scroll.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new DarkScrollBarUI());
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.setCorner(ScrollPaneConstants.UPPER_RIGHT_CORNER, darkCorner());
        scroll.setCorner(ScrollPaneConstants.LOWER_RIGHT_CORNER, darkCorner());
        scroll.setCorner(ScrollPaneConstants.LOWER_LEFT_CORNER, darkCorner());
    }

    private static JComponent darkCorner() {
        JPanel panel = new JPanel();
        panel.setBackground(PANEL);
        return panel;
    }

    private static final class DarkScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            trackColor = PANEL;
            thumbColor = new Color(0x314156);
        }
        @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
        private JButton zeroButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            return button;
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
            g.setColor(PANEL); g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
            if (!scrollbar.isEnabled() || bounds.isEmpty()) return;
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging ? ACCENT_BLUE : new Color(0x3B4C63));
            int pad = 2;
            g2.fillRoundRect(bounds.x + pad, bounds.y + pad, Math.max(3, bounds.width - pad * 2),
                    Math.max(3, bounds.height - pad * 2), 7, 7);
            g2.dispose();
        }
    }

    private enum Glyph implements Icon {
        NEW, OPEN, FOLDER, SAVE, FIND, REPLACE, FILE, CLOSE, UP, DOWN, LEFT, RIGHT, EXPANDED, PLUS, MINUS, DIRTY;

        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }

        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D pen = (Graphics2D) g.create();
            pen.translate(x, y);
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            pen.setColor(c.isEnabled() ? c.getForeground() : RIM);
            switch (this) {
                case NEW, FILE -> {
                    line(pen, 3,1, 10,1, 14,5, 14,15, 3,15, 3,1);
                    line(pen, 10,1, 10,5, 14,5);
                    if (this == NEW) {
                        pen.drawLine(6, 10, 10, 10);
                        pen.drawLine(8, 8, 8, 12);
                    }
                }
                case OPEN -> {
                    line(pen, 6,5, 6,1, 11,1, 14,4, 14,15, 6,15, 6,12);
                    pen.drawLine(1, 8, 10, 8);
                    line(pen, 7,5, 10,8, 7,11);
                }
                case FOLDER -> line(pen, 1,3, 6,3, 8,5, 15,5, 15,13, 1,13, 1,3);
                case SAVE -> {
                    line(pen, 2,2, 11,2, 14,5, 14,14, 2,14, 2,2);
                    line(pen, 5,2, 5,6, 10,6, 10,2);
                    line(pen, 5,14, 5,10, 11,10, 11,14);
                }
                case FIND -> {
                    pen.drawOval(2, 2, 9, 9);
                    pen.drawLine(10, 10, 14, 14);
                }
                case REPLACE -> {
                    line(pen, 2,5, 14,5, 11,2);
                    line(pen, 14,11, 2,11, 5,14);
                }
                case CLOSE -> {
                    pen.drawLine(4, 4, 12, 12);
                    pen.drawLine(4, 12, 12, 4);
                }
                case DIRTY -> {
                    pen.setColor(ACCENT);
                    pen.fillOval(4, 4, 8, 8);
                }
                case LEFT, RIGHT, EXPANDED -> {
                    if (c instanceof JTree) pen.setColor(MUTED);
                    if (this == EXPANDED) pen.rotate(Math.PI / 2, 8, 8);
                    if (this == LEFT) pen.rotate(Math.PI, 8, 8);
                    line(pen, 6,4, 10,8, 6,12);
                }
                case UP, DOWN -> {
                    if (this == DOWN) pen.rotate(Math.PI, 8, 8);
                    pen.drawLine(8, 3, 8, 13);
                    line(pen, 3,8, 8,3, 13,8);
                }
                case PLUS, MINUS -> {
                    pen.drawLine(3, 8, 13, 8);
                    if (this == PLUS) pen.drawLine(8, 3, 8, 13);
                }
            }
            pen.dispose();
        }

        private static void line(Graphics2D pen, int... points) {
            Path2D path = new Path2D.Float();
            path.moveTo(points[0], points[1]);
            for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
            pen.draw(path);
        }
    }

    private static class GlassButton extends JButton {
        GlassButton(String text, String description, boolean primary) {
            super(text);
            setFont(UI_FONT);
            setIconTextGap(8);
            setForeground(primary ? ACCENT : TEXT);
            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(6, 10, 6, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(description);
            getAccessibleContext().setAccessibleName(description);
        }

        @Override protected void paintComponent(Graphics g) {
            ButtonModel model = getModel();
            if (isEnabled() && (model.isPressed() || model.isRollover() || hasFocus())) {
                Graphics2D layer = (Graphics2D) g.create();
                layer.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int arc = Math.min(22, getHeight() - 6);
                if (model.isPressed() || model.isRollover()) {
                    layer.setColor(model.isPressed() ? PRESSED : HOVER);
                    layer.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, arc, arc);
                }
                if (hasFocus()) {
                    layer.setColor(ACCENT);
                    layer.setStroke(new BasicStroke(2f));
                    layer.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, arc, arc);
                }
                layer.dispose();
            }
            super.paintComponent(g);
        }
    }

    private static final class DarkTabbedPaneUI extends BasicTabbedPaneUI {
        @Override protected void installDefaults() {
            super.installDefaults();
            tabAreaInsets = new Insets(0, 0, 0, 0);
            contentBorderInsets = new Insets(0, 0, 0, 0);
            tabInsets = new Insets(6, 12, 6, 8);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
        }
        @Override protected JButton createScrollButton(int direction) {
            boolean next = direction == SwingConstants.EAST;
            // JTabbedPane treats non-UIResource children as document tabs.
            class ScrollButton extends GlassButton implements javax.swing.plaf.UIResource {
                ScrollButton() { super("", next ? "右へスクロール" : "左へスクロール", false); }
            }
            JButton button = new ScrollButton();
            button.setIcon(next ? Glyph.RIGHT : Glyph.LEFT);
            button.setDisabledIcon(button.getIcon());
            button.setFocusable(false);
            button.setOpaque(true);
            button.setBackground(PANEL);
            button.setBorder(new EmptyBorder(0, 0, 0, 0));
            button.setPreferredSize(new Dimension(24, 46));
            return button;
        }
        @Override protected int calculateTabHeight(int placement, int index, int fontHeight) {
            return Math.max(46, super.calculateTabHeight(placement, index, fontHeight));
        }
        @Override protected void paintTabBackground(Graphics g, int placement, int index, int x, int y, int w, int h, boolean selected) {
            if (selected) {
                GlassSurface.paintSurface(g, x + 4, y + 5, w - 8, h - 10, 14, SELECTION);
            } else if (index == getRolloverTab()) {
                g.setColor(HOVER);
                g.fillRoundRect(x + 4, y + 5, w - 8, h - 10, 28, 28);
            }
        }
        @Override protected void setRolloverTab(int index) {
            int old = getRolloverTab();
            super.setRolloverTab(index);
            if (old != index) tabPane.repaint(0, 0, tabPane.getWidth(), maxTabHeight);
        }
        @Override protected void paintTabArea(Graphics g, int placement, int selectedIndex) {
            int width = tabPane.getWidth();
            if (tabPane.getTabCount() > 0) {
                Rectangle last = rects[tabPane.getTabCount() - 1];
                width = Math.max(width, last.x + last.width);
            }
            GlassSurface.paintSurface(g, 0, 0, width, maxTabHeight, 0, STRIP);
            super.paintTabArea(g, placement, selectedIndex);
        }
        @Override protected void paintTabBorder(Graphics g, int placement, int index, int x, int y, int w, int h, boolean selected) {
        }
        @Override protected void paintContentBorder(Graphics g, int placement, int selectedIndex) {}
        @Override protected void paintFocusIndicator(Graphics g, int placement, Rectangle[] rects, int index,
                                                       Rectangle iconRect, Rectangle textRect, boolean selected) {
            if (!tabPane.hasFocus() || !selected) return;
            Rectangle r = rects[index];
            g.setColor(ACCENT);
            g.drawRoundRect(r.x + 4, r.y + 5, r.width - 9, r.height - 11, 26, 26);
        }
    }

    private static final class MainWindow extends JFrame {
        private static final int EXPLORER_WIDTH = 272;
        private static final int MIN_ZOOM = 50;
        private static final int MAX_ZOOM = 200;
        private static final int ZOOM_STEP = 10;
        private final JTabbedPane tabs = new JTabbedPane();
        private final JPanel explorerHost = new GlassSurface(new BorderLayout(), SIDEBAR, 4, 16);
        private final JLabel statusLeft = new JLabel(" 準備完了");
        private final JLabel statusRight = new JLabel("UTF-8   1行、1列  ");
        private final JButton zoomReset = new GlassButton("100%", "表示倍率を100%に戻す (Ctrl+0)", false);
        private int zoomPercent = 100;
        private Path projectRoot;

        MainWindow() {
            super("LumaCode");
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            setMinimumSize(new Dimension(860, 560));
            setSize(1280, 800);
            setLocationRelativeTo(null);
            setIconImage(createAppIcon());

            JPanel root = new JPanel(new BorderLayout());
            root.setBackground(BG);
            root.add(createTopBar(), BorderLayout.NORTH);

            explorerHost.setBorder(new EmptyBorder(5, 5, 12, 5));
            explorerHost.setPreferredSize(new Dimension(EXPLORER_WIDTH, 100));
            explorerHost.setMinimumSize(new Dimension(190, 100));
            explorerHost.add(createEmptyExplorer(), BorderLayout.CENTER);

            tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
            tabs.setFont(UI_FONT);
            tabs.setMinimumSize(new Dimension(460, 200));
            tabs.setUI(new DarkTabbedPaneUI());
            tabs.addComponentListener(new ComponentAdapter() {
                @Override public void componentResized(ComponentEvent e) {
                    int index = tabs.getSelectedIndex();
                    if (index < 0) return;
                    JComponent header = (JComponent) tabs.getTabComponentAt(index);
                    if (header != null) header.scrollRectToVisible(new Rectangle(0, 0, header.getWidth(), header.getHeight()));
                }
            });
            tabs.addChangeListener(e -> {
                for (int i = 0; i < tabs.getTabCount(); i++) {
                    if (tabs.getTabComponentAt(i) instanceof TabHeader header) header.updateSelection();
                }
                updateStatus();
            });
            JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, explorerHost, tabs);
            split.setUI(new BasicSplitPaneUI() {
                @Override public BasicSplitPaneDivider createDefaultDivider() {
                    return new BasicSplitPaneDivider(this) {
                        @Override public void paint(Graphics g) {
                            g.setColor(PANEL);
                            g.fillRect(0, 0, getWidth(), getHeight());
                            g.setColor(RIM);
                            g.fillRoundRect(1, getHeight() / 2 - 16, 3, 32, 3, 3);
                        }
                    };
                }
            });
            split.setBackground(PANEL);
            split.setDividerSize(5);
            split.setBorder(null);
            split.setResizeWeight(0);
            split.setDividerLocation(EXPLORER_WIDTH);
            root.add(split, BorderLayout.CENTER);
            root.add(createStatusBar(), BorderLayout.SOUTH);
            setContentPane(root);
            installGlobalShortcuts();
            addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { closeApplication(); }
            });
        }

        private Component createTopBar() {
            JPanel top = new JPanel(new BorderLayout(16, 0));
            top.setBorder(new EmptyBorder(8, 20, 8, 16));
            Image logo = getIconImage().getScaledInstance(28, 28, Image.SCALE_SMOOTH);
            JLabel brand = new JLabel("LumaCode", new ImageIcon(logo) {
                @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                    Graphics2D pen = (Graphics2D) g.create();
                    pen.clip(new java.awt.geom.RoundRectangle2D.Float(x, y, 28, 28, 12, 12));
                    super.paintIcon(c, pen, x, y);
                    pen.dispose();
                }
            }, SwingConstants.LEFT);
            brand.setIconTextGap(8);
            Font brandFont = new Font("Segoe UI Variable", Font.BOLD, 19);
            brand.setFont(brandFont.getFamily().equals(Font.DIALOG) ? new Font("Segoe UI", Font.BOLD, 18) : brandFont);
            brand.setBorder(commandDivider(false));
            brand.setPreferredSize(new Dimension(152, 36));
            top.add(brand, BorderLayout.WEST);

            JPanel files = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
            files.setOpaque(false);
            files.add(toolButton(Glyph.NEW, "新規", "新規タブ (Ctrl+N)", e -> newDocument()));
            files.add(toolButton(Glyph.OPEN, "開く", "ファイルを開く (Ctrl+O)", e -> chooseFiles()));
            files.add(toolButton(Glyph.FOLDER, "フォルダー", "フォルダーを開く (Ctrl+Shift+O)", e -> chooseFolder()));
            files.add(toolButton(Glyph.SAVE, "保存", "保存 (Ctrl+S)", e -> saveCurrent(false)));
            top.add(files, BorderLayout.CENTER);
            JPanel editing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
            editing.setOpaque(false);
            editing.setBorder(commandDivider(true));
            editing.add(toolButton(Glyph.FIND, "検索", "検索 (Ctrl+F)", e -> showSearch(false)));
            editing.add(toolButton(Glyph.REPLACE, "置換", "置換 (Ctrl+H)", e -> showSearch(true)));
            top.add(editing, BorderLayout.EAST);
            return new GlassToolbar(top);
        }

        private static Border commandDivider(boolean left) {
            return new AbstractBorder() {
                @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                    g.setColor(new Color(255, 255, 255, 56));
                    int edge = left ? x : x + w - 1;
                    g.drawLine(edge, y + 6, edge, y + h - 7);
                }
            };
        }

        private static JButton toolButton(Glyph icon, String text, String tip, ActionListener action) {
            JButton button = new GlassButton(text, tip, icon == Glyph.NEW);
            button.setIcon(icon);
            if (!text.isEmpty()) {
                button.setFont(COMMAND_FONT);
                button.setBorder(new EmptyBorder(6, 12, 6, 12));
                button.setForeground(icon == Glyph.NEW ? new Color(0x89FFE4) : Color.WHITE);
            }
            if (text.isEmpty()) {
                button.setBorder(new EmptyBorder(4, 4, 4, 4));
                button.setPreferredSize(new Dimension(28, 28));
            }
            button.addActionListener(action);
            return button;
        }

        private JLabel explorerTitle() {
            JLabel title = new JLabel("エクスプローラー");
            title.setFont(COMMAND_FONT.deriveFont(14f));
            title.setForeground(TEXT);
            title.setPreferredSize(new Dimension(100, 40));
            title.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(200, 230, 255, 35)), new EmptyBorder(0, 14, 0, 0)));
            return title;
        }

        private Component createEmptyExplorer() {
            JPanel empty = new JPanel(new BorderLayout());
            empty.setOpaque(false);
            empty.add(explorerTitle(), BorderLayout.NORTH);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 12));
            actions.setOpaque(false);
            JButton open = toolButton(Glyph.FOLDER, "フォルダーを開く", "フォルダーを開く (Ctrl+Shift+O)", e -> chooseFolder());
            open.setForeground(ACCENT);
            actions.add(open);
            empty.add(actions, BorderLayout.CENTER);
            return empty;
        }

        private Component createStatusBar() {
            JPanel bar = new GlassSurface(new BorderLayout(12, 0), STRIP, 0, 0);
            bar.setBorder(new EmptyBorder(4, 16, 4, 10));
            statusLeft.setForeground(TEXT);
            statusLeft.setFont(SMALL_FONT);
            statusLeft.addPropertyChangeListener("text", e -> statusLeft.setToolTipText(statusLeft.getText().strip()));
            statusRight.setForeground(TEXT);
            statusRight.setFont(SMALL_FONT);
            JPanel details = new JPanel(new BorderLayout(12, 0));
            details.setOpaque(false);
            details.add(statusRight, BorderLayout.CENTER);
            JPanel zoom = new GlassSurface(new FlowLayout(FlowLayout.CENTER, 2, 2), SELECTION, 0, 15);
            zoom.add(toolButton(Glyph.MINUS, "", "縮小 (Ctrl+-)", e -> changeZoom(-ZOOM_STEP)));
            zoomReset.setFont(SMALL_FONT);
            zoomReset.setBorder(new EmptyBorder(2, 4, 2, 4));
            zoomReset.setPreferredSize(new Dimension(54, 28));
            zoomReset.addActionListener(e -> resetZoom());
            zoom.add(zoomReset);
            zoom.add(toolButton(Glyph.PLUS, "", "拡大 (Ctrl++)", e -> changeZoom(ZOOM_STEP)));
            details.add(zoom, BorderLayout.EAST);
            bar.add(statusLeft, BorderLayout.CENTER);
            bar.add(details, BorderLayout.EAST);
            return bar;
        }

        void newDocument() {
            int index = 1;
            String title;
            do title = "無題-" + index++; while (findTitle(title) >= 0);
            addDocument(new DocumentTab(this, null, title, "", StandardCharsets.UTF_8, false));
        }

        private int findTitle(String title) {
            for (int i = 0; i < tabs.getTabCount(); i++) {
                DocumentTab d = (DocumentTab) tabs.getComponentAt(i);
                if (d.displayName.equals(title)) return i;
            }
            return -1;
        }

        void openPath(Path path) {
            path = path.toAbsolutePath().normalize();
            if (Files.isDirectory(path)) {
                openFolder(path);
                return;
            }
            if (!Files.isRegularFile(path)) return;
            for (int i = 0; i < tabs.getTabCount(); i++) {
                DocumentTab tab = (DocumentTab) tabs.getComponentAt(i);
                if (path.equals(tab.file)) {
                    tabs.setSelectedIndex(i);
                    return;
                }
            }
            try {
                long size = Files.size(path);
                if (size > 16L * 1024 * 1024) {
                    int answer = JOptionPane.showConfirmDialog(this,
                            "このファイルのサイズは " + (size / 1024 / 1024) + " MBです。開きますか？\n大きなファイルでは構文の色分けが制限されます。",
                            "大きなファイル", JOptionPane.YES_NO_OPTION);
                    if (answer != JOptionPane.YES_OPTION) return;
                }
                DecodedText decoded = readText(path);
                addDocument(new DocumentTab(this, path, path.getFileName().toString(), decoded.text(), decoded.charset(), decoded.bom()));
                showFileStatus("開きました", path);
            } catch (IOException ex) {
                showError("ファイルを開けませんでした。", ex);
            }
        }

        private void showFileStatus(String action, Path path) {
            Path name = projectRoot != null && path.startsWith(projectRoot) ? projectRoot.relativize(path) : path.getFileName();
            statusLeft.setText(action + "    " + name);
            statusLeft.setToolTipText(path.toString());
        }

        private static DecodedText readText(Path path) throws IOException {
            byte[] bytes = Files.readAllBytes(path);
            if (bytes.length >= 3 && bytes[0] == (byte) 0xEF && bytes[1] == (byte) 0xBB && bytes[2] == (byte) 0xBF) {
                return new DecodedText(new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8), StandardCharsets.UTF_8, true);
            }
            if (bytes.length >= 2 && bytes[0] == (byte)0xFF && bytes[1] == (byte)0xFE)
                return new DecodedText(new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16LE), StandardCharsets.UTF_16LE, true);
            if (bytes.length >= 2 && bytes[0] == (byte)0xFE && bytes[1] == (byte)0xFF)
                return new DecodedText(new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16BE), StandardCharsets.UTF_16BE, true);

            Charset utf16 = likelyUtf16(bytes);
            if (utf16 != null) return new DecodedText(decodeStrict(bytes, utf16), utf16, false);
            try {
                return new DecodedText(decodeStrict(bytes, StandardCharsets.UTF_8), StandardCharsets.UTF_8, false);
            } catch (CharacterCodingException ignored) {}

            Charset iso2022 = Charset.forName("ISO-2022-JP");
            for (int i = 0; i + 2 < bytes.length; i++) {
                if (bytes[i] == 0x1B && (bytes[i + 1] == '$' || bytes[i + 1] == '(')) {
                    try { return new DecodedText(decodeStrict(bytes, iso2022), iso2022, false); }
                    catch (CharacterCodingException ignored) { break; }
                }
            }
            Charset best = null;
            String bestText = null;
            int bestScore = Integer.MIN_VALUE;
            for (Charset candidate : List.of(Charset.forName("windows-31j"), Charset.forName("EUC-JP"), Charset.forName("windows-1252"))) {
                try {
                    String value = decodeStrict(bytes, candidate);
                    int score = textScore(value, candidate);
                    if (score > bestScore) { best = candidate; bestText = value; bestScore = score; }
                } catch (CharacterCodingException ignored) {}
            }
            if (bestText != null) return new DecodedText(bestText, best, false);
            return new DecodedText(new String(bytes, Charset.forName("windows-31j")), Charset.forName("windows-31j"), false);
        }

        private static String decodeStrict(byte[] bytes, Charset charset) throws CharacterCodingException {
            return charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        }

        private static Charset likelyUtf16(byte[] bytes) {
            if (bytes.length < 4) return null;
            int evenZero = 0, oddZero = 0, pairs = Math.min(bytes.length / 2, 2048);
            for (int i = 0; i < pairs * 2; i += 2) {
                if (bytes[i] == 0) evenZero++;
                if (bytes[i + 1] == 0) oddZero++;
            }
            if (evenZero > pairs / 3 && oddZero < pairs / 20) return StandardCharsets.UTF_16BE;
            if (oddZero > pairs / 3 && evenZero < pairs / 20) return StandardCharsets.UTF_16LE;
            return null;
        }

        private static int textScore(String text, Charset charset) {
            int score = charset.name().equalsIgnoreCase("windows-31j") ? 2 : 0;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if ((c >= '\u3040' && c <= '\u30FF') || (c >= '\u4E00' && c <= '\u9FFF')) score += 8;
                else if (c == '\n' || c == '\r' || c == '\t' || c >= 0x20) score++;
                else score -= 12;
            }
            return score;
        }

        private record DecodedText(String text, Charset charset, boolean bom) {}

        private void addDocument(DocumentTab doc) {
            doc.applyZoom(zoomPercent);
            tabs.addTab(doc.displayName, doc);
            int i = tabs.indexOfComponent(doc);
            tabs.setTabComponentAt(i, new TabHeader(doc));
            tabs.setSelectedComponent(doc);
            SwingUtilities.invokeLater(() -> doc.editor.requestFocusInWindow());
        }

        private void chooseFiles() {
            List<Path> selected = runWindowsPicker("open", null);
            if (selected == null) selected = fallbackOpenFiles();
            for (Path path : selected) openPath(path);
        }

        private void chooseFolder() {
            List<Path> selected = runWindowsPicker("folder", null);
            if (selected != null) {
                if (!selected.isEmpty()) openFolder(selected.get(0));
                return;
            }
            fallbackOpenFolder();
        }

        private List<Path> fallbackOpenFiles() {
            FileDialog dialog = new FileDialog(this, "ファイルを開く", FileDialog.LOAD);
            dialog.setDirectory(pickerStart().toString());
            dialog.setMultipleMode(true);
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
            List<Path> selected = Arrays.stream(dialog.getFiles()).map(File::toPath).toList();
            dialog.dispose();
            return selected;
        }

        private void fallbackOpenFolder() {
            LookAndFeel previous = UIManager.getLookAndFeel();
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                JFileChooser chooser = new JFileChooser(pickerStart().toFile());
                chooser.setDialogTitle("フォルダーを開く");
                chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                chooser.setAcceptAllFileFilterUsed(false);
                chooser.putClientProperty("FileChooser.useShellFolder", Boolean.TRUE);
                SwingUtilities.updateComponentTreeUI(chooser);
                if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
                    openFolder(chooser.getSelectedFile().toPath());
            } catch (UnsupportedLookAndFeelException | ClassNotFoundException |
                     InstantiationException | IllegalAccessException ex) {
                JOptionPane.showMessageDialog(this, "Windowsのフォルダー選択画面を開けませんでした。",
                        "LumaCode", JOptionPane.ERROR_MESSAGE);
            } finally {
                if (previous != null) {
                    try { UIManager.setLookAndFeel(previous); }
                    catch (UnsupportedLookAndFeelException ignored) {}
                }
            }
        }

        private List<Path> runWindowsPicker(String mode, String suggestedName) {
            Path output = null;
            try {
                Path helper = nativePickerPath();
                if (helper == null || !Files.isRegularFile(helper)) return null;
                output = Files.createTempFile("lumacode-picker-", ".txt");
                List<String> command = new ArrayList<>();
                command.add(helper.toString());
                command.add(mode);
                command.add(output.toString());
                command.add(pickerStart().toString());
                if (suggestedName != null) command.add(suggestedName);
                Process process = new ProcessBuilder(command).start();
                int exit = process.waitFor();
                if (exit != 0) return null;
                List<Path> selected = new ArrayList<>();
                for (String line : Files.readAllLines(output, StandardCharsets.UTF_8)) {
                    if (!line.isBlank()) selected.add(Path.of(line).toAbsolutePath().normalize());
                }
                return selected;
            } catch (IOException ex) {
                return null;
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return List.of();
            } finally {
                if (output != null) {
                    try { Files.deleteIfExists(output); }
                    catch (IOException ignored) {}
                }
            }
        }

        private static Path nativePickerPath() {
            try {
                Path location = Path.of(LumaCode.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                if (Files.isRegularFile(location)) return location.getParent().resolve("NativeFilePicker.exe");
                Path besideClasses = location.getParent() == null ? null : location.getParent().resolve("app").resolve("NativeFilePicker.exe");
                if (besideClasses != null && Files.isRegularFile(besideClasses)) return besideClasses;
            } catch (Exception ignored) {}
            Path development = Path.of("build", "app", "NativeFilePicker.exe").toAbsolutePath();
            return Files.isRegularFile(development) ? development : null;
        }

        /** Registers the packaged launcher as an Open With candidate without changing defaults. */
        void registerWithWindows() {
            String appPath = System.getProperty("jpackage.app-path");
            if (appPath == null || appPath.isBlank())
                appPath = ProcessHandle.current().info().command().orElse(null);
            if (appPath == null) return;
            Path executable;
            try { executable = Path.of(appPath).toAbsolutePath().normalize(); }
            catch (InvalidPathException ex) { return; }
            if (!executable.getFileName().toString().equalsIgnoreCase("LumaCode.exe") || !Files.isRegularFile(executable)) return;
            Path helper = nativePickerPath();
            if (helper == null || !Files.isRegularFile(helper)) return;
            Thread registration = new Thread(() -> {
                try { new ProcessBuilder(helper.toString(), "register", executable.toString(),
                        Long.toString(ProcessHandle.current().pid())).start().waitFor(); }
                catch (IOException ignored) {}
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            }, "lumacode-windows-registration");
            registration.setDaemon(true);
            registration.start();
        }

        private Path pickerStart() {
            if (projectRoot != null && Files.isDirectory(projectRoot)) return projectRoot;
            DocumentTab doc = current();
            if (doc != null && doc.file != null && doc.file.getParent() != null) return doc.file.getParent();
            return Path.of(System.getProperty("user.home"));
        }

        private void openFolder(Path rootPath) {
            projectRoot = rootPath.toAbsolutePath().normalize();
            FileNode rootNode = new FileNode(projectRoot);
            DefaultTreeModel model = new DefaultTreeModel(rootNode);
            rootNode.load();
            JTree tree = new JTree(model) {
                @Override protected void paintComponent(Graphics g) {
                    int[] rows = getSelectionRows();
                    if (rows != null) {
                        for (int row : rows) {
                            Rectangle bounds = getRowBounds(row);
                            if (bounds == null || !g.hitClip(0, bounds.y, getWidth(), bounds.height)) continue;
                            GlassSurface.paintSurface(g, 6, bounds.y + 1, getWidth() - 12, bounds.height - 2, 10, SELECTION);
                            if (hasFocus() && row == getLeadSelectionRow()) {
                                g.setColor(ACCENT);
                                g.drawRoundRect(6, bounds.y + 1, getWidth() - 13, bounds.height - 3, 20, 20);
                            }
                        }
                    }
                    super.paintComponent(g);
                }
            };
            tree.setOpaque(false);
            tree.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { tree.repaint(); }
                @Override public void focusLost(FocusEvent e) { tree.repaint(); }
            });
            tree.setRootVisible(true);
            tree.setShowsRootHandles(true);
            tree.putClientProperty("JTree.lineStyle", "None");
            tree.setForeground(TEXT);
            tree.setRowHeight(30);
            tree.setBorder(new EmptyBorder(8, 2, 8, 2));
            tree.setFont(LABEL_FONT);
            tree.setCellRenderer(new ExplorerRenderer());
            tree.addTreeWillExpandListener(new TreeWillExpandListener() {
                @Override public void treeWillExpand(TreeExpansionEvent e) { ((FileNode)e.getPath().getLastPathComponent()).load(); model.reload((TreeNode)e.getPath().getLastPathComponent()); }
                @Override public void treeWillCollapse(TreeExpansionEvent e) {}
            });
            tree.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        TreePath selection = tree.getPathForLocation(e.getX(), e.getY());
                        if (selection != null) {
                            FileNode node = (FileNode) selection.getLastPathComponent();
                            if (Files.isRegularFile(node.path)) openPath(node.path);
                        }
                    }
                }
            });
            JPanel view = new JPanel(new BorderLayout());
            view.setOpaque(false);
            JLabel title = explorerTitle();
            JScrollPane scroll = new JScrollPane(tree);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            styleScrollPane(scroll);
            view.add(title, BorderLayout.NORTH);
            view.add(scroll, BorderLayout.CENTER);
            explorerHost.removeAll();
            explorerHost.add(view);
            explorerHost.revalidate();
            explorerHost.repaint();
            setTitle("LumaCode — " + projectRoot.getFileName());
        }

        boolean saveCurrent(boolean saveAs) {
            DocumentTab doc = current();
            return doc == null || saveDocument(doc, saveAs);
        }

        private boolean saveDocument(DocumentTab doc, boolean saveAs) {
            Path target = doc.file;
            if (saveAs || target == null) {
                List<Path> selected = runWindowsPicker("save", doc.displayName);
                if (selected == null) {
                    FileDialog dialog = new FileDialog(this, "名前を付けて保存", FileDialog.SAVE);
                    dialog.setDirectory(pickerStart().toString());
                    dialog.setFile(doc.displayName);
                    dialog.setLocationRelativeTo(this);
                    dialog.setVisible(true);
                    if (dialog.getFile() == null) { dialog.dispose(); return false; }
                    target = Path.of(dialog.getDirectory(), dialog.getFile()).toAbsolutePath().normalize();
                    dialog.dispose();
                } else {
                    if (selected.isEmpty()) return false;
                    target = selected.get(0);
                }
            }
            try {
                try {
                    writeText(target, doc.editor.getText(), doc.charset, doc.bom);
                } catch (CharacterCodingException encodingError) {
                    int answer = JOptionPane.showConfirmDialog(this,
                            "現在の文字コード（" + encodingLabel(doc.charset, doc.bom) + "）では保存できない文字が含まれています。\nUTF-8に変換して保存しますか？",
                            "文字コードの変換", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (answer != JOptionPane.YES_OPTION) return false;
                    doc.charset = StandardCharsets.UTF_8;
                    doc.bom = false;
                    writeText(target, doc.editor.getText(), doc.charset, false);
                }
                doc.file = target;
                doc.displayName = target.getFileName().toString();
                doc.language = Language.fromName(doc.displayName);
                doc.setDirty(false);
                doc.highlighter.rehighlight();
                refreshTab(doc);
                showFileStatus("保存しました", target);
                return true;
            } catch (IOException ex) {
                showError("ファイルを保存できませんでした。", ex);
                return false;
            }
        }

        private void refreshTab(DocumentTab doc) {
            int i = tabs.indexOfComponent(doc);
            if (i >= 0 && tabs.getTabComponentAt(i) instanceof TabHeader header) header.refresh();
            updateStatus();
        }

        void closeDocument(DocumentTab doc) {
            if (doc.dirty) {
                int answer = JOptionPane.showConfirmDialog(this,
                        doc.displayName + " の変更を保存しますか？", "未保存の変更",
                        JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
                if (answer == JOptionPane.CANCEL_OPTION || answer == JOptionPane.CLOSED_OPTION) return;
                if (answer == JOptionPane.YES_OPTION && !saveDocument(doc, false)) return;
            }
            doc.highlighter.stop();
            tabs.remove(doc);
            if (tabs.getTabCount() == 0) newDocument();
        }

        private void closeApplication() {
            List<DocumentTab> docs = new ArrayList<>();
            for (int i = 0; i < tabs.getTabCount(); i++) docs.add((DocumentTab)tabs.getComponentAt(i));
            for (DocumentTab doc : docs) {
                if (doc.dirty) {
                    tabs.setSelectedComponent(doc);
                    int answer = JOptionPane.showConfirmDialog(this,
                            doc.displayName + " の変更を保存しますか？", "LumaCodeを終了",
                            JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (answer == JOptionPane.CANCEL_OPTION || answer == JOptionPane.CLOSED_OPTION) return;
                    if (answer == JOptionPane.YES_OPTION && !saveDocument(doc, false)) return;
                }
            }
            dispose();
        }

        DocumentTab current() {
            Component c = tabs.getSelectedComponent();
            return c instanceof DocumentTab d ? d : null;
        }

        void documentChanged(DocumentTab doc) {
            if (!doc.loading && !doc.dirty) {
                doc.setDirty(true);
                refreshTab(doc);
            }
        }

        void updateStatus() {
            DocumentTab doc = current();
            if (doc == null) return;
            int caret = doc.editor.getCaretPosition();
            Element root = doc.editor.getDocument().getDefaultRootElement();
            int line = root.getElementIndex(caret);
            int col = caret - root.getElement(line).getStartOffset();
            statusRight.setText(encodingLabel(doc.charset, doc.bom) + "     " + doc.language.label + "     " + (line + 1) + " 行  " + (col + 1) + " 列");
        }

        private static void writeText(Path target, String text, Charset charset, boolean bom) throws IOException {
            java.nio.ByteBuffer encoded = charset.newEncoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .encode(java.nio.CharBuffer.wrap(text));
            byte[] body = new byte[encoded.remaining()];
            encoded.get(body);
            byte[] prefix = bom ? bomFor(charset) : new byte[0];
            byte[] output;
            if (prefix.length == 0) {
                output = body;
            } else {
                output = Arrays.copyOf(prefix, prefix.length + body.length);
                System.arraycopy(body, 0, output, prefix.length, body.length);
            }
            Path parent = target.toAbsolutePath().normalize().getParent();
            if (parent == null) throw new IOException("保存先フォルダーを特定できません。");
            Path temporary = Files.createTempFile(parent, ".lumacode-", ".tmp");
            try {
                Files.write(temporary, output, StandardOpenOption.TRUNCATE_EXISTING);
                try {
                    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
        }

        private static byte[] bomFor(Charset charset) {
            if (charset.equals(StandardCharsets.UTF_8)) return new byte[]{(byte)0xEF, (byte)0xBB, (byte)0xBF};
            if (charset.equals(StandardCharsets.UTF_16LE)) return new byte[]{(byte)0xFF, (byte)0xFE};
            if (charset.equals(StandardCharsets.UTF_16BE)) return new byte[]{(byte)0xFE, (byte)0xFF};
            return new byte[0];
        }

        private static String encodingLabel(Charset charset, boolean bom) {
            String name = charset.name();
            if (name.equalsIgnoreCase("windows-31j")) name = "Shift_JIS";
            return name + (bom ? " BOM" : "");
        }

        private void showSearch(boolean replace) {
            DocumentTab doc = current();
            if (doc != null) doc.search().openBar(replace);
        }

        private void changeZoom(int delta) { setZoom(zoomPercent + delta); }

        private void setZoom(int percent) {
            int bounded = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, percent));
            if (bounded == zoomPercent) { Toolkit.getDefaultToolkit().beep(); return; }
            zoomPercent = bounded;
            zoomReset.setText(zoomPercent + "%");
            for (int i = 0; i < tabs.getTabCount(); i++)
                ((DocumentTab)tabs.getComponentAt(i)).applyZoom(zoomPercent);
            statusLeft.setText(" 表示倍率  " + zoomPercent + "%");
        }

        private void resetZoom() {
            if (zoomPercent == 100) return;
            setZoom(100);
        }

        private void goToLine() {
            DocumentTab doc = current();
            if (doc == null) return;
            String value = JOptionPane.showInputDialog(this, "移動先の行番号を入力してください。", "指定行へ移動", JOptionPane.PLAIN_MESSAGE);
            if (value == null) return;
            try {
                int line = Math.max(1, Integer.parseInt(value.trim()));
                Element root = doc.editor.getDocument().getDefaultRootElement();
                int target = Math.min(line - 1, root.getElementCount() - 1);
                doc.editor.setCaretPosition(root.getElement(target).getStartOffset());
                doc.editor.requestFocusInWindow();
            } catch (NumberFormatException ignored) { Toolkit.getDefaultToolkit().beep(); }
        }

        private void installGlobalShortcuts() {
            JRootPane root = getRootPane();
            bind(root, "control N", "new", this::newDocument);
            bind(root, "control O", "open", this::chooseFiles);
            bind(root, "control shift O", "folder", this::chooseFolder);
            bind(root, "control S", "save", () -> saveCurrent(false));
            bind(root, "control shift S", "saveAs", () -> saveCurrent(true));
            bind(root, "control F", "find", () -> showSearch(false));
            bind(root, "control H", "replace", () -> showSearch(true));
            bind(root, "control G", "line", this::goToLine);
            bind(root, "control W", "close", () -> { DocumentTab d = current(); if (d != null) closeDocument(d); });
            bind(root, "control EQUALS", "zoomIn", () -> changeZoom(ZOOM_STEP));
            bind(root, "control shift EQUALS", "zoomInShift", () -> changeZoom(ZOOM_STEP));
            bind(root, "control PLUS", "zoomInPlus", () -> changeZoom(ZOOM_STEP));
            bind(root, "control shift SEMICOLON", "zoomInJis", () -> changeZoom(ZOOM_STEP));
            bind(root, "control ADD", "zoomInNumpad", () -> changeZoom(ZOOM_STEP));
            bind(root, "control MINUS", "zoomOut", () -> changeZoom(-ZOOM_STEP));
            bind(root, "control SUBTRACT", "zoomOutNumpad", () -> changeZoom(-ZOOM_STEP));
            bind(root, "control 0", "zoomReset", this::resetZoom);
        }

        private static void bind(JComponent c, String key, String name, Runnable action) {
            c.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), name);
            c.getActionMap().put(name, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { action.run(); }});
        }

        private void installDropTarget() {
            new DropTarget(this, DnDConstants.ACTION_COPY, new DropTargetAdapter() {
                @Override public void drop(DropTargetDropEvent e) {
                    try {
                        e.acceptDrop(DnDConstants.ACTION_COPY);
                        @SuppressWarnings("unchecked") List<File> files = (List<File>) e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                        for (File f : files) openPath(f.toPath());
                        e.dropComplete(true);
                    } catch (Exception ex) { e.dropComplete(false); }
                }
            });
        }

        private void showError(String message, Exception ex) {
            JOptionPane.showMessageDialog(this, message, "LumaCode", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static final class DocumentTab extends JPanel {
        final MainWindow owner;
        final CodeEditor editor = new CodeEditor();
        final SyntaxHighlighter highlighter;
        private SearchBar search;
        final LineNumbers lineNumbers;
        Path file;
        String displayName;
        Language language;
        Charset charset;
        boolean bom;
        boolean dirty;
        boolean loading = true;

        DocumentTab(MainWindow owner, Path file, String name, String content, Charset charset, boolean bom) {
            super(new BorderLayout());
            this.owner = owner;
            this.file = file;
            this.displayName = name;
            this.language = Language.fromName(name);
            this.charset = charset;
            this.bom = bom;
            setBackground(BG);
            // Swing maps Ctrl+H to backspace in text components. Let the window handle it.
            editor.getInputMap().put(KeyStroke.getKeyStroke("control H"), "none");
            editor.setText(content);
            editor.setCaretPosition(0);
            editor.enableUndo();
            lineNumbers = new LineNumbers(editor);
            JScrollPane scroll = new JScrollPane(editor);
            scroll.setBorder(null);
            scroll.setRowHeaderView(lineNumbers);
            scroll.getViewport().setBackground(BG);
            styleScrollPane(scroll);
            add(scroll, BorderLayout.CENTER);
            highlighter = new SyntaxHighlighter(this);
            editor.getDocument().addDocumentListener(new DocumentListener() {
                private void changed(DocumentEvent e) { lineNumbers.revalidate(); lineNumbers.repaint(); highlighter.schedule(e.getOffset(), e.getLength()); owner.documentChanged(DocumentTab.this); }
                @Override public void insertUpdate(DocumentEvent e) { changed(e); }
                @Override public void removeUpdate(DocumentEvent e) { changed(e); }
                @Override public void changedUpdate(DocumentEvent e) {}
            });
            editor.addCaretListener(e -> owner.updateStatus());
            loading = false;
            highlighter.rehighlight();
        }

        SearchBar search() {
            if (search == null) {
                search = new SearchBar(this);
                add(search, BorderLayout.NORTH);
                search.setVisible(false);
                revalidate();
            }
            return search;
        }

        void setDirty(boolean value) { dirty = value; }

        void applyZoom(int percent) {
            int editorSize = Math.max(8, Math.round(CODE_FONT.getSize2D() * percent / 100f));
            editor.setCodeFont(CODE_FONT.deriveFont((float)editorSize));
            lineNumbers.setZoomPercent(percent);
            editor.revalidate();
            editor.repaint();
        }
    }

    private static final class CodeEditor extends JTextPane {
        private final UndoManager undoManager = new UndoManager();

        private static final class CodeDocument extends DefaultStyledDocument {
            private Font wideFont = JAPANESE_CODE_FONT;

            @Override public Font getFont(AttributeSet attributes) {
                return attributes.isDefined(SyntaxHighlighter.WIDE_TEXT) ? wideFont : super.getFont(attributes);
            }
        }

        CodeEditor() {
            super(new CodeDocument());
            setCodeFont(CODE_FONT);
            StyleConstants.setLineSpacing(getStyledDocument().getStyle(StyleContext.DEFAULT_STYLE), .20f);
            setBackground(BG);
            setForeground(TEXT);
            setCaretColor(ACCENT);
            setSelectionColor(new Color(0x284B63));
            setSelectedTextColor(Color.WHITE);
            setMargin(new Insets(12, 12, 40, 24));
            putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
            setFocusTraversalKeysEnabled(false);
            InputMap im = getInputMap();
            ActionMap am = getActionMap();
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), "insert-spaces");
            am.put("insert-spaces", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { replaceSelection("    "); }
            });
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, InputEvent.CTRL_DOWN_MASK), "toggle-comment");
            am.put("toggle-comment", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { toggleLineComment(); }
            });
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "undo-text");
            am.put("undo-text", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    if (undoManager.canUndo()) undoManager.undo(); else Toolkit.getDefaultToolkit().beep();
                }
            });
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), "redo-text");
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK), "redo-text");
            am.put("redo-text", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    if (undoManager.canRedo()) undoManager.redo(); else Toolkit.getDefaultToolkit().beep();
                }
            });
        }

        private void setCodeFont(Font font) {
            // Match the actual rounded advance at each zoom level, including fractional DPI.
            int cellWidth = getFontMetrics(font).charWidth('0');
            CodeDocument document = (CodeDocument) getStyledDocument();
            document.wideFont = StyleContext.getDefaultStyleContext()
                    .getFont(JAPANESE_CODE_FONT.getFamily(), Font.PLAIN, 2 * cellWidth);
            setFont(font);
        }

        void enableUndo() {
            undoManager.setLimit(500);
            getDocument().addUndoableEditListener(e -> {
                if (e.getEdit() instanceof AbstractDocument.DefaultDocumentEvent event &&
                        event.getType() == DocumentEvent.EventType.CHANGE) return;
                undoManager.addEdit(e.getEdit());
            });
            undoManager.discardAllEdits();
        }

        /** Code lines stay on one visual row; long lines use horizontal scrolling. */
        @Override public boolean getScrollableTracksViewportWidth() {
            Container parent = getParent();
            if (!(parent instanceof JViewport viewport)) return true;
            Dimension preferred = getUI().getPreferredSize(this);
            return preferred == null || preferred.width <= viewport.getWidth();
        }

        @Override public void setSize(Dimension size) {
            Container parent = getParent();
            if (parent instanceof JViewport viewport && size.width < viewport.getWidth())
                size = new Dimension(viewport.getWidth(), size.height);
            super.setSize(size);
        }

        private void toggleLineComment() {
            try {
                int start = getSelectionStart();
                Element root = getDocument().getDefaultRootElement();
                Element line = root.getElement(root.getElementIndex(start));
                int offset = line.getStartOffset();
                int length = Math.max(0, line.getEndOffset() - offset - 1);
                String text = getDocument().getText(offset, length);
                int indent = 0;
                while (indent < text.length() && Character.isWhitespace(text.charAt(indent))) indent++;
                if (text.startsWith("//", indent)) getDocument().remove(offset + indent, 2);
                else getDocument().insertString(offset + indent, "//", null);
            } catch (BadLocationException ignored) {}
        }
    }

    private static final class LineNumbers extends JComponent implements CaretListener, DocumentListener {
        private final JTextPane editor;
        private Font font = CODE_FONT.deriveFont(12f);
        LineNumbers(JTextPane editor) {
            this.editor = editor;
            setFont(font);
            setForeground(new Color(0x93A4BB));
            setBackground(BG);
            editor.addCaretListener(this);
            editor.getDocument().addDocumentListener(this);
            setBorder(new MatteBorder(0, 0, 0, 1, BORDER));
        }
        void setZoomPercent(int percent) {
            font = CODE_FONT.deriveFont(Math.max(8f, 12f * percent / 100f));
            setFont(font);
            revalidate();
            repaint();
        }
        @Override public Dimension getPreferredSize() {
            int lines = Math.max(1, editor.getDocument().getDefaultRootElement().getElementCount());
            int digits = Math.max(3, String.valueOf(lines).length());
            return new Dimension(26 + getFontMetrics(font).charWidth('0') * digits, editor.getHeight());
        }
        @Override protected void paintComponent(Graphics g) {
            g.setColor(getBackground()); g.fillRect(0, 0, getWidth(), getHeight());
            Rectangle clip = g.getClipBounds();
            Element root = editor.getDocument().getDefaultRootElement();
            int caretLine = root.getElementIndex(editor.getCaretPosition());
            ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(font);
            FontMetrics fm = g.getFontMetrics();
            int ascent = editor.getFontMetrics(editor.getFont()).getAscent();
            for (int i = 0; i < root.getElementCount(); i++) {
                try {
                    Rectangle2D r = editor.modelToView2D(root.getElement(i).getStartOffset());
                    if (r == null || r.getY() > clip.getMaxY()) break;
                    if (r.getMaxY() < clip.getY()) continue;
                    g.setColor(i == caretLine ? ACCENT : getForeground());
                    String n = String.valueOf(i + 1);
                    int x = getWidth() - fm.stringWidth(n) - 9;
                    int y = (int)r.getY() + ascent;
                    g.drawString(n, x, y);
                } catch (BadLocationException ignored) {}
            }
        }
        private void update() { revalidate(); repaint(); }
        @Override public void caretUpdate(CaretEvent e) { repaint(); }
        @Override public void insertUpdate(DocumentEvent e) { update(); }
        @Override public void removeUpdate(DocumentEvent e) { update(); }
        @Override public void changedUpdate(DocumentEvent e) {}
    }

    private static final class SyntaxHighlighter {
        // Mark full-width runs independently of syntax. The document resolves their font at display time.
        private static final String WIDE_TEXT = "lumacode.wide";
        private static final Pattern WIDE_RUN = Pattern.compile("[\\p{IsHan}\\p{InHiragana}\\p{InKatakana}\\u3000-\\u303F\\uFF01-\\uFF60\\uFFE0-\\uFFE6]+");
        private static final AttributeSet WIDE_STYLE = StyleContext.getDefaultStyleContext()
                .addAttribute(SimpleAttributeSet.EMPTY, WIDE_TEXT, true);
        private static final int MAX_HIGHLIGHT = 2 * 1024 * 1024;
        private static final int FULL_EDIT_HIGHLIGHT = 64 * 1024;
        private static final int EDIT_CONTEXT = 8 * 1024;
        private final DocumentTab tab;
        private final javax.swing.Timer timer;
        private final StyleContext styles = new StyleContext();
        private final AttributeSet normal = style(TEXT);
        private final AttributeSet keyword = style(new Color(0xC792EA));
        private final AttributeSet type = style(new Color(0x82AAFF));
        private final AttributeSet string = style(new Color(0xC3E88D));
        private final AttributeSet number = style(new Color(0xF78C6C));
        private final AttributeSet comment = style(new Color(0x8B9CAF));
        private final AttributeSet annotation = style(new Color(0xFFCB6B));
        private boolean painting;
        private int pendingStart = Integer.MAX_VALUE;
        private int pendingEnd;

        SyntaxHighlighter(DocumentTab tab) {
            this.tab = tab;
            timer = new javax.swing.Timer(120, e -> rehighlightPending());
            timer.setRepeats(false);
        }
        private AttributeSet style(Color color) {
            SimpleAttributeSet s = new SimpleAttributeSet();
            StyleConstants.setForeground(s, color);
            // Synthetic bold can widen a monospace glyph at intermediate zoom levels.
            StyleConstants.setBold(s, false);
            return styles.addAttributes(SimpleAttributeSet.EMPTY, s);
        }
        void schedule(int offset, int length) {
            if (painting) return;
            pendingStart = Math.min(pendingStart, Math.max(0, offset));
            pendingEnd = Math.max(pendingEnd, offset + Math.max(1, length));
            timer.restart();
        }
        void stop() { timer.stop(); }
        private void rehighlightPending() {
            StyledDocument doc = tab.editor.getStyledDocument();
            int start = pendingStart;
            int end = pendingEnd;
            pendingStart = Integer.MAX_VALUE;
            pendingEnd = 0;
            if (start == Integer.MAX_VALUE || doc.getLength() > MAX_HIGHLIGHT) return;
            if (doc.getLength() <= FULL_EDIT_HIGHLIGHT || end - start >= FULL_EDIT_HIGHLIGHT) {
                rehighlight();
                return;
            }
            Element root = doc.getDefaultRootElement();
            int contextualStart = Math.max(0, start - EDIT_CONTEXT);
            int contextualEnd = Math.min(doc.getLength(), end + EDIT_CONTEXT);
            int firstLine = root.getElementIndex(contextualStart);
            int lastLine = root.getElementIndex(contextualEnd);
            int rangeStart = root.getElement(firstLine).getStartOffset();
            int rangeEnd = Math.min(doc.getLength(), root.getElement(lastLine).getEndOffset());
            highlightRange(rangeStart, rangeEnd);
        }
        void rehighlight() {
            StyledDocument doc = tab.editor.getStyledDocument();
            if (doc.getLength() > MAX_HIGHLIGHT) return;
            highlightRange(0, doc.getLength());
        }
        private void highlightRange(int rangeStart, int rangeEnd) {
            StyledDocument doc = tab.editor.getStyledDocument();
            JViewport viewport = (JViewport)SwingUtilities.getAncestorOfClass(JViewport.class, tab.editor);
            Point viewPosition = viewport == null ? null : viewport.getViewPosition();
            painting = true;
            try {
                int length = Math.max(0, Math.min(doc.getLength(), rangeEnd) - rangeStart);
                String text = doc.getText(rangeStart, length);
                doc.setCharacterAttributes(rangeStart, length, normal, true);
                Language lang = tab.language;
                Language.PatternSet patterns = lang.patterns();
                apply(doc, text, patterns.keyword(), keyword, rangeStart);
                apply(doc, text, patterns.type(), type, rangeStart);
                apply(doc, text, CommonPatterns.NUMBER, number, rangeStart);
                apply(doc, text, patterns.annotation(), annotation, rangeStart);
                applyLexical(doc, text, patterns.string(), patterns.comment(), rangeStart);
                Matcher wide = WIDE_RUN.matcher(text);
                while (wide.find()) {
                    doc.setCharacterAttributes(rangeStart + wide.start(), wide.end() - wide.start(), WIDE_STYLE, false);
                }
            } catch (BadLocationException ignored) {
            } finally {
                painting = false;
                if (viewport != null && viewPosition != null) {
                    SwingUtilities.invokeLater(() -> {
                        Dimension view = viewport.getViewSize();
                        Dimension extent = viewport.getExtentSize();
                        int x = Math.max(0, Math.min(viewPosition.x, Math.max(0, view.width - extent.width)));
                        int y = Math.max(0, Math.min(viewPosition.y, Math.max(0, view.height - extent.height)));
                        viewport.setViewPosition(new Point(x, y));
                    });
                }
            }
        }
        private static void apply(StyledDocument doc, String text, Pattern pattern, AttributeSet style, int baseOffset) {
            if (pattern == null) return;
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) doc.setCharacterAttributes(baseOffset + matcher.start(), matcher.end() - matcher.start(), style, true);
        }
        private void applyLexical(StyledDocument doc, String text, Pattern strings, Pattern comments, int baseOffset) {
            if (strings == null && comments == null) return;
            int position = 0;
            Matcher stringMatcher = strings == null ? null : strings.matcher(text);
            Matcher commentMatcher = comments == null ? null : comments.matcher(text);
            while (position < text.length()) {
                boolean hasString = stringMatcher != null && stringMatcher.find(position);
                boolean hasComment = commentMatcher != null && commentMatcher.find(position);
                if (!hasString && !hasComment) break;
                boolean chooseString = hasString && (!hasComment || stringMatcher.start() <= commentMatcher.start());
                Matcher chosen = chooseString ? stringMatcher : commentMatcher;
                doc.setCharacterAttributes(baseOffset + chosen.start(), chosen.end() - chosen.start(), chooseString ? string : comment, true);
                position = Math.max(chosen.end(), position + 1);
            }
        }
    }

    private static final class SearchBar extends GlassSurface {
        private final DocumentTab tab;
        private static final class SearchField extends JTextField {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D layer = (Graphics2D)g.create();
                layer.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                layer.setColor(new Color(0x131E2D));
                layer.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                layer.dispose();
                super.paintComponent(g);
            }
        }
        private final JTextField find = new SearchField();
        private final JTextField replace = new SearchField();
        private final JCheckBox matchCase = checkBox("Aa", "大文字・小文字を区別");
        private final JCheckBox regex = checkBox(".*", "正規表現で検索");
        private final JLabel count = new JLabel("0 件");
        private final JPanel controls = new JPanel(new BorderLayout(4, 0));
        private final JPanel replaceGroup = new JPanel(new BorderLayout(8, 0));
        private final List<Object> highlights = new ArrayList<>();

        SearchBar(DocumentTab tab) {
            super(new BorderLayout(0, 6), SEARCH, 5, 16);
            this.tab = tab;
            setBorder(new EmptyBorder(14, 22, 14, 16));
            JPanel searchRow = new JPanel(new BorderLayout(8, 0));
            initRow(searchRow, "検索", find);
            initRow(replaceGroup, "置換", replace);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            actions.setOpaque(false);
            actions.add(MainWindow.toolButton(Glyph.UP, "", "前の一致へ", e -> previous()));
            actions.add(MainWindow.toolButton(Glyph.DOWN, "", "次の一致へ (Enter)", e -> next()));
            actions.add(matchCase);
            actions.add(regex);
            count.setForeground(TEXT);
            count.setFont(SMALL_FONT);

            controls.setOpaque(false);
            controls.add(actions, BorderLayout.WEST);
            controls.add(count, BorderLayout.CENTER);
            controls.add(MainWindow.toolButton(Glyph.CLOSE, "", "検索バーを閉じる (Esc)", e -> hideBar()), BorderLayout.EAST);
            searchRow.add(controls, BorderLayout.EAST);

            JPanel replacements = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            replacements.setOpaque(false);
            replacements.add(button("置換", "選択中の一致を置換", e -> replaceOne()));
            replacements.add(button("すべて置換", "すべての一致を置換", e -> replaceAll()));
            Dimension actionSize = new Dimension(246, 34);
            controls.setPreferredSize(actionSize);
            replacements.setPreferredSize(actionSize);
            replaceGroup.add(replacements, BorderLayout.EAST);
            add(searchRow, BorderLayout.NORTH);
            add(replaceGroup, BorderLayout.CENTER);
            find.getDocument().addDocumentListener(new DocumentListener() {
                private void changed() { highlightMatches(); }
                @Override public void insertUpdate(DocumentEvent e) { changed(); }
                @Override public void removeUpdate(DocumentEvent e) { changed(); }
                @Override public void changedUpdate(DocumentEvent e) { changed(); }
            });
            matchCase.addActionListener(e -> highlightMatches());
            regex.addActionListener(e -> highlightMatches());
            find.addActionListener(e -> next());
            MainWindow.bind(this, "ESCAPE", "hide", this::hideBar);
        }

        private static void initRow(JPanel row, String label, JTextField field) {
            row.setOpaque(false);
            JLabel caption = new JLabel(label);
            caption.setLabelFor(field);
            row.add(caption, BorderLayout.WEST);
            row.add(field, BorderLayout.CENTER);
            field.getInputMap().put(KeyStroke.getKeyStroke("control H"), "none");
            field.setOpaque(false);
            field.setSelectionColor(new Color(0x284B63));
            field.setSelectedTextColor(Color.WHITE);
            field.setBorder(fieldBorder(RIM));
            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { field.setBorder(fieldBorder(ACCENT)); }
                @Override public void focusLost(FocusEvent e) { field.setBorder(fieldBorder(RIM)); }
            });
        }

        private static Border fieldBorder(Color color) {
            return new AbstractBorder() {
                @Override public Insets getBorderInsets(Component c, Insets insets) {
                    insets.set(6, 10, 6, 10);
                    return insets;
                }
                @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                    Graphics2D layer = (Graphics2D)g.create();
                    layer.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    layer.setColor(color);
                    layer.drawRoundRect(x, y, w - 1, h - 1, 16, 16);
                    layer.dispose();
                }
            };
        }
        private static JCheckBox checkBox(String text, String description) {
            JCheckBox box = new JCheckBox(text);
            box.setUI(new javax.swing.plaf.basic.BasicToggleButtonUI());
            box.setBorder(new AbstractBorder() {
                @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                    if (!c.hasFocus()) return;
                    g.setColor(ACCENT);
                    g.drawRect(x, y, w - 1, h - 1);
                }
            });
            box.setHorizontalAlignment(SwingConstants.CENTER);
            box.setPreferredSize(new Dimension(32, 28));
            box.setRolloverEnabled(true);
            box.setFocusPainted(false);
            box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            box.getModel().addChangeListener(e -> {
                ButtonModel model = box.getModel();
                box.setForeground(model.isSelected() ? ACCENT : TEXT);
                box.setOpaque(model.isSelected() || model.isRollover());
                box.setBackground(model.isSelected() ? new Color(0x224441) : RIM);
            });
            box.setOpaque(false);
            box.setForeground(TEXT);
            box.setFont(UI_FONT);
            box.setToolTipText(description);
            box.getAccessibleContext().setAccessibleName(description);
            return box;
        }
        private JButton button(String text, String description, ActionListener action) {
            JButton b = new GlassButton(text, description, false);
            b.addActionListener(action);
            return b;
        }
        void openBar(boolean replacing) {
            setVisible(true);
            replaceGroup.setVisible(replacing);
            String selected = tab.editor.getSelectedText();
            if (selected != null && !selected.contains("\n") && selected.length() < 200) find.setText(selected);
            revalidate();
            find.requestFocusInWindow();
            find.selectAll();
            highlightMatches();
        }
        private void hideBar() {
            clearHighlights(); setVisible(false); tab.editor.requestFocusInWindow();
        }
        private Pattern pattern() {
            String query = find.getText();
            if (query.isEmpty()) return null;
            String source = regex.isSelected() ? query : Pattern.quote(query);
            try { return Pattern.compile(source, matchCase.isSelected() ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE); }
            catch (PatternSyntaxException e) { showError("正規表現が正しくありません"); return null; }
        }
        // Swing selection offsets use one character per newline, including in CRLF files.
        private String documentText() {
            Document document = tab.editor.getDocument();
            try { return document.getText(0, document.getLength()); }
            catch (BadLocationException e) { throw new IllegalStateException(e); }
        }

        private List<int[]> matches() {
            Pattern p = pattern();
            List<int[]> out = new ArrayList<>();
            if (p == null) {
                if (find.getText().isEmpty()) showCount(0);
                return out;
            }
            Matcher m = p.matcher(documentText());
            while (m.find() && out.size() < 10000) {
                if (m.start() != m.end()) out.add(new int[]{m.start(), m.end()});
            }
            showCount(out.size());
            return out;
        }
        private void showCount(int total) {
            if (count.getParent() != controls) {
                controls.add(count, BorderLayout.CENTER);
                count.setForeground(TEXT);
                revalidate();
            }
            count.setText(total + " 件");
        }

        private void showError(String message) {
            add(count, BorderLayout.SOUTH);
            count.setForeground(new Color(0xFFB59F));
            count.setText(message);
            revalidate();
        }

        private void highlightMatches() {
            clearHighlights();
            List<int[]> all = matches();
            Highlighter h = tab.editor.getHighlighter();
            for (int[] m : all) {
                try { highlights.add(h.addHighlight(m[0], m[1], new DefaultHighlighter.DefaultHighlightPainter(new Color(0x32495C)))); }
                catch (BadLocationException ignored) {}
            }
        }
        private void clearHighlights() {
            Highlighter h = tab.editor.getHighlighter(); for (Object tag : highlights) h.removeHighlight(tag); highlights.clear();
        }
        private void next() { selectMatch(false); }
        private void previous() { selectMatch(true); }
        private void selectMatch(boolean backwards) {
            List<int[]> all = matches(); if (all.isEmpty()) { Toolkit.getDefaultToolkit().beep(); return; }
            int boundary = backwards ? tab.editor.getSelectionStart() : tab.editor.getSelectionEnd();
            int[] target = backwards ? all.get(all.size() - 1) : all.get(0);
            if (backwards) { for (int[] m : all) if (m[0] < boundary) target = m; else break; }
            else { for (int[] m : all) if (m[0] >= boundary) { target = m; break; } }
            tab.editor.requestFocusInWindow(); tab.editor.select(target[0], target[1]);
        }
        private void replaceOne() {
            String selected = tab.editor.getSelectedText();
            Pattern p = pattern();
            if (selected == null || p == null || !p.matcher(selected).matches()) { next(); return; }
            try {
                String value = regex.isSelected() ? p.matcher(selected).replaceFirst(replace.getText()) : replace.getText();
                tab.editor.replaceSelection(value); next(); highlightMatches();
            } catch (IllegalArgumentException e) { showError("置換文字列が正しくありません"); }
        }
        private void replaceAll() {
            Pattern p = pattern(); if (p == null) return;
            String text = documentText();
            try {
                String value = p.matcher(text).replaceAll(regex.isSelected() ? replace.getText() : Matcher.quoteReplacement(replace.getText()));
                tab.editor.select(0, tab.editor.getDocument().getLength());
                tab.editor.replaceSelection(value);
                highlightMatches();
            } catch (IllegalArgumentException e) { showError("置換文字列が正しくありません"); }
        }
    }

    private static final class TabHeader extends JPanel {
        private final DocumentTab doc;
        private final JLabel label = new JLabel();
        TabHeader(DocumentTab doc) {
            super(new BorderLayout(12, 0));
            this.doc = doc;
            setOpaque(false);
            label.setFont(LABEL_FONT);
            label.setIcon(Glyph.FILE);
            label.setIconTextGap(8);
            add(label, BorderLayout.CENTER);
            JButton close = MainWindow.toolButton(Glyph.CLOSE, "", "タブを閉じる (Ctrl+W)", e -> doc.owner.closeDocument(doc));
            close.setPreferredSize(new Dimension(24, 24));
            close.setForeground(MUTED);
            add(close, BorderLayout.EAST);
            refresh();
        }

        @Override public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            JTabbedPane tabs = doc.owner.tabs;
            int columns = Math.min(3, Math.max(1, tabs.getTabCount()));
            int available = tabs.getWidth() / columns - 24;
            size.width = Math.max(112, Math.min(size.width, Math.min(280, available)));
            return size;
        }

        void updateSelection() {
            label.setForeground(doc.owner.current() == doc ? Color.WHITE : MUTED);
        }

        void refresh() {
            String tip = doc.file == null ? doc.displayName : doc.file.toString();
            label.setToolTipText(tip);
            int index = doc.owner.tabs.indexOfComponent(doc);
            if (index >= 0) doc.owner.tabs.setToolTipTextAt(index, tip);
            label.setText(doc.displayName);
            label.setIcon(doc.dirty ? Glyph.DIRTY : Glyph.FILE);
            updateSelection();
        }
    }

    private static final class FileNode extends DefaultMutableTreeNode {
        final Path path;
        boolean loaded;
        final boolean folder;
        FileNode(Path path) {
            super(path);
            this.path = path;
            folder = Files.isDirectory(path);
            if (folder) add(new DefaultMutableTreeNode("loading"));
        }
        void load() {
            if (loaded || !folder) return;
            loaded = true;
            removeAllChildren();
            try (var stream = Files.list(path)) {
                stream.filter(p -> !p.getFileName().toString().startsWith("."))
                        .sorted(Comparator.<Path, Boolean>comparing(p -> !Files.isDirectory(p)).thenComparing(p -> p.getFileName().toString().toLowerCase()))
                        .limit(1000).forEach(p -> add(new FileNode(p)));
            } catch (IOException ignored) {}
        }
        @Override public String toString() { Path name = path.getFileName(); return name == null ? path.toString() : name.toString(); }
    }

    private static final class ExplorerRenderer extends JLabel implements TreeCellRenderer {
        ExplorerRenderer() {
            setFont(LABEL_FONT);
            setBorder(new EmptyBorder(2, 2, 2, 3));
            setIconTextGap(8);
        }

        @Override public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected,
                                                                  boolean expanded, boolean leaf, int row, boolean focus) {
            boolean folder = value instanceof FileNode node && node.folder;
            setText(value.toString());
            setIcon(folder ? Glyph.FOLDER : Glyph.FILE);
            setForeground(selected ? Color.WHITE : folder ? ACCENT_BLUE : TEXT);
            return this;
        }
    }

    private enum Language {
        JAVA("Java", () -> new PatternSet(javaLike(), types("class|interface|enum|record|String|Object|Integer|Long|Double|Boolean|List|Map|Set|Optional|void|int|long|double|float|boolean|char|byte|short|var"), strings(), comments(), annotation())),
        JS("JavaScript", () -> new PatternSet(words("break|case|catch|class|const|continue|debugger|default|delete|do|else|export|extends|finally|for|from|function|get|if|import|in|instanceof|let|new|of|return|set|static|super|switch|this|throw|try|typeof|var|void|while|with|yield|async|await"), types("Array|Object|String|Number|Boolean|Promise|Map|Set|Date|RegExp|Error|null|undefined|true|false"), Pattern.compile("(?:`(?:\\\\.|[^`])*`|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*')", Pattern.DOTALL), comments(), null)),
        PYTHON("Python", () -> new PatternSet(words("and|as|assert|async|await|break|case|class|continue|def|del|elif|else|except|False|finally|for|from|global|if|import|in|is|lambda|match|None|nonlocal|not|or|pass|raise|return|True|try|while|with|yield"), types("str|int|float|bool|list|dict|set|tuple|bytes|object|self"), Pattern.compile("(?:\"\"\".*?\"\"\"|'''.*?'''|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*')", Pattern.DOTALL), Pattern.compile("#.*$", Pattern.MULTILINE), Pattern.compile("@\\w+"))),
        HTML("HTML/XML", () -> new PatternSet(Pattern.compile("</?[A-Za-z][\\w:-]*|/?>|<!DOCTYPE\\b", Pattern.CASE_INSENSITIVE), Pattern.compile("\\b[A-Za-z_:][-\\w:.]*(?=\\s*=)"), Pattern.compile("(?:\"[^\"]*\"|'[^']*')"), Pattern.compile("<!--[\\s\\S]*?-->"), null)),
        CSS("CSS", () -> new PatternSet(words("important|inherit|initial|unset|revert|from|to"), Pattern.compile("(?:#[A-Za-z_-][\\w-]*|\\.[A-Za-z_-][\\w-]*|--[\\w-]+|[A-Za-z-]+(?=\\s*:))"), strings(), comments(), Pattern.compile("@[\\w-]+"))),
        JSON("JSON", () -> new PatternSet(Pattern.compile("\\b(?:true|false|null)\\b"), null, strings(), null, null)),
        SQL("SQL", () -> new PatternSet(words("select|from|where|join|left|right|inner|outer|on|as|insert|into|values|update|set|delete|create|alter|drop|table|view|index|and|or|not|null|is|in|exists|between|like|group|by|order|having|limit|offset|union|all|distinct|case|when|then|else|end|primary|foreign|key|references"), types("varchar|text|integer|int|bigint|decimal|numeric|boolean|date|timestamp|json|uuid"), strings(), Pattern.compile("--.*$|/\\*[\\s\\S]*?\\*/", Pattern.MULTILINE), null)),
        MARKDOWN("Markdown", () -> new PatternSet(Pattern.compile("(?m)^#{1,6}(?=\\s)|\\*\\*|__|`{1,3}|^[-*+]\\s|^\\d+\\.\\s"), Pattern.compile("(?m)^>"), Pattern.compile("`[^`]+`|\\[[^]]+](?=\\()"), Pattern.compile("(?m)^\\s*<!--.*?-->$"), null)),
        YAML("YAML", () -> new PatternSet(Pattern.compile("\\b(?:true|false|null|yes|no|on|off)\\b", Pattern.CASE_INSENSITIVE), Pattern.compile("(?m)^[ \\t-]*[\\w.-]+(?=\\s*:)|[&*!][\\w.-]+"), strings(), Pattern.compile("#.*$", Pattern.MULTILINE), null)),
        CLIKE("C / C++ / C#", () -> new PatternSet(words("auto|break|case|catch|class|const|constexpr|continue|default|delete|do|else|enum|explicit|export|extern|finally|for|foreach|friend|if|inline|namespace|new|null|nullptr|operator|override|private|protected|public|readonly|return|sizeof|static|struct|switch|template|this|throw|try|typedef|typename|union|using|virtual|volatile|while|async|await"), types("bool|byte|char|decimal|double|float|int|long|object|sbyte|short|string|uint|ulong|ushort|void|wchar_t|size_t"), strings(), comments(), Pattern.compile("(?m)^\\s*#\\w+|\\[\\w+(?:\\([^]]*\\))?]"))),
        RUST("Rust", () -> new PatternSet(words("as|async|await|break|const|continue|crate|dyn|else|enum|extern|false|fn|for|if|impl|in|let|loop|match|mod|move|mut|pub|ref|return|self|Self|static|struct|super|trait|true|type|unsafe|use|where|while"), types("bool|char|str|String|i8|i16|i32|i64|i128|isize|u8|u16|u32|u64|u128|usize|f32|f64|Option|Result|Vec|Box"), strings(), comments(), Pattern.compile("#\\!?\\[[^]]+]"))),
        GO("Go", () -> new PatternSet(words("break|case|chan|const|continue|default|defer|else|fallthrough|for|func|go|goto|if|import|interface|map|package|range|return|select|struct|switch|type|var"), types("bool|byte|complex64|complex128|error|float32|float64|int|int8|int16|int32|int64|rune|string|uint|uint8|uint16|uint32|uint64|uintptr|true|false|nil"), strings(), comments(), null)),
        SHELL("Shell", () -> new PatternSet(words("case|do|done|elif|else|esac|fi|for|function|if|in|select|then|time|until|while|export|local|readonly|return"), null, strings(), Pattern.compile("#.*$", Pattern.MULTILINE), Pattern.compile("\\$\\{?[A-Za-z_][\\w]*}?"))),
        TEXT("プレーンテキスト", () -> new PatternSet(null, null, null, null, null));

        final String label;
        private final java.util.function.Supplier<PatternSet> patternFactory;
        private volatile PatternSet patterns;
        Language(String label, java.util.function.Supplier<PatternSet> patternFactory) {
            this.label = label;
            this.patternFactory = patternFactory;
        }
        PatternSet patterns() {
            PatternSet result = patterns;
            if (result == null) {
                synchronized (this) {
                    result = patterns;
                    if (result == null) patterns = result = patternFactory.get();
                }
            }
            return result;
        }
        private record PatternSet(Pattern keyword, Pattern type, Pattern string, Pattern comment, Pattern annotation) {}
        static Language fromName(String name) {
            String n = name.toLowerCase(Locale.ROOT);
            if (n.endsWith(".java") || n.endsWith(".kt") || n.endsWith(".kts")) return JAVA;
            if (n.endsWith(".js") || n.endsWith(".jsx") || n.endsWith(".ts") || n.endsWith(".tsx") || n.endsWith(".mjs") || n.endsWith(".vue") || n.endsWith(".astro")) return JS;
            if (n.endsWith(".py") || n.endsWith(".pyw")) return PYTHON;
            if (n.endsWith(".html") || n.endsWith(".htm") || n.endsWith(".xml") || n.endsWith(".svg")) return HTML;
            if (n.endsWith(".css") || n.endsWith(".scss") || n.endsWith(".sass") || n.endsWith(".less")) return CSS;
            if (n.endsWith(".json") || n.endsWith(".jsonc")) return JSON;
            if (n.endsWith(".sql")) return SQL;
            if (n.endsWith(".md") || n.endsWith(".markdown")) return MARKDOWN;
            if (n.endsWith(".yaml") || n.endsWith(".yml") || n.endsWith(".toml")) return YAML;
            if (n.endsWith(".c") || n.endsWith(".h") || n.endsWith(".cpp") || n.endsWith(".hpp") || n.endsWith(".cc") || n.endsWith(".cs")) return CLIKE;
            if (n.endsWith(".rs")) return RUST;
            if (n.endsWith(".go")) return GO;
            if (n.endsWith(".sh") || n.endsWith(".bash") || n.endsWith(".ps1") || n.endsWith(".bat") || n.endsWith(".cmd")) return SHELL;
            return TEXT;
        }
        private static Pattern words(String words) { return Pattern.compile("\\b(?:" + words + ")\\b", Pattern.CASE_INSENSITIVE); }
        private static Pattern types(String types) { return Pattern.compile("\\b(?:" + types + ")\\b"); }
        private static Pattern javaLike() { return words("abstract|assert|break|case|catch|class|const|continue|default|do|else|enum|exports|extends|final|finally|for|goto|if|implements|import|instanceof|interface|module|native|new|non-sealed|open|opens|package|permits|private|protected|provides|public|record|requires|return|sealed|static|strictfp|super|switch|synchronized|this|throw|throws|to|transient|transitive|try|uses|volatile|while|with|yield|true|false|null"); }
        private static Pattern strings() { return Pattern.compile("(?:\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*')", Pattern.DOTALL); }
        private static Pattern comments() { return Pattern.compile("//.*$|/\\*[\\s\\S]*?\\*/", Pattern.MULTILINE); }
        private static Pattern annotation() { return Pattern.compile("@\\w+(?:\\.\\w+)*"); }
    }

    private static final class CommonPatterns {
        static final Pattern NUMBER = Pattern.compile("(?<![\\w])(?:0[xX][0-9a-fA-F_]+|0[bB][01_]+|\\d[\\d_]*(?:\\.\\d[\\d_]*)?(?:[eE][+-]?\\d+)?[fFdDlL]?)(?![\\w])");
    }

    private static synchronized Image createAppIcon() {
        if (cachedAppIcon != null) return cachedAppIcon;
        java.net.URL resource = LumaCode.class.getResource("/lumacode-logo.png");
        if (resource == null) throw new IllegalStateException("Logo resource was not found.");
        cachedAppIcon = new ImageIcon(resource).getImage();
        return cachedAppIcon;
    }
}
