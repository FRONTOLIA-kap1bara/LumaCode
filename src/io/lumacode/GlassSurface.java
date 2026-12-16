package io.lumacode;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Lower-contrast companion to the toolbar. All coordinates are local to the control. */
@SuppressWarnings("serial")
class GlassSurface extends JPanel {
    enum Material {
        SIDEBAR(0x1D303B, 0x182331, 0x21273D),
        STRIP(0x233B46, 0x1E2B3D, 0x2B304A),
        SEARCH(0x284351, 0x243449, 0x343956),
        SELECTION(0x35616B, 0x344F69, 0x424B70);

        final Color left;
        final Color middle;
        final Color right;

        Material(int left, int middle, int right) {
            this.left = new Color(left);
            this.middle = new Color(middle);
            this.right = new Color(right);
        }
    }

    private final Material material;
    private final int inset;
    private final int radius;

    GlassSurface(LayoutManager layout, Material material, int inset, int radius) {
        super(layout);
        this.material = material;
        this.inset = inset;
        this.radius = radius;
        setOpaque(false);
    }

    static boolean isOpaqueMode() {
        return Boolean.getBoolean("lumacode.opaqueToolbar")
                || Boolean.TRUE.equals(Toolkit.getDefaultToolkit().getDesktopProperty("win.highContrast.on"));
    }

    @Override protected void paintComponent(Graphics g) {
        paintSurface(g, inset, inset, getWidth() - inset * 2, getHeight() - inset * 2, radius, material);
    }

    static void paintSurface(Graphics g, int x, int y, int width, int height, int radius, Material material) {
        if (width < 2 || height < 2) return;
        Graphics2D layer = (Graphics2D) g.create(x, y, width, height);
        try {
            layer.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape shape = new RoundRectangle2D.Float(.5f, .5f, width - 1, height - 1, radius * 2, radius * 2);
            if (isOpaqueMode()) {
                layer.setColor(material == Material.SELECTION ? new Color(0x365A74) : new Color(0x1A2431));
                layer.fill(shape);
                layer.setColor(new Color(0x8495AC));
                layer.draw(shape);
                return;
            }

            layer.setPaint(new LinearGradientPaint(0, 0, width, height * .35f,
                    new float[]{0, .53f, 1}, new Color[]{material.left, material.middle, material.right}));
            layer.fill(shape);
            Shape original = layer.getClip();
            layer.clip(shape);
            // A low-contrast reflection at the same angle as the toolbar's upper light.
            boolean sidebar = material == Material.SIDEBAR;
            float depth = sidebar ? Math.min(148, height) : height;
            Path2D.Float fold = new Path2D.Float();
            fold.moveTo(0, depth * .68);
            fold.curveTo(width * .15, depth * .72, width * .48, depth * .08, width, depth * .24);
            fold.lineTo(width, 0);
            fold.lineTo(0, 0);
            fold.closePath();
            layer.setPaint(new GradientPaint(0, 0, new Color(164, 220, 255, sidebar ? 20 : 28),
                    0, depth, new Color(94, 178, 231, 0)));
            layer.fill(fold);
            layer.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 12),
                    0, depth, new Color(3, 11, 25, 32)));
            layer.fillRect(0, 0, width, height);
            layer.setPaint(new GradientPaint(0, 0, new Color(222, 252, 255, 31),
                    0, 4, new Color(176, 213, 245, 0)));
            layer.fillRect(0, 0, width, 4);
            if (sidebar) {
                layer.setPaint(new GradientPaint(0, height - 130, new Color(69, 102, 162, 0),
                        width, height, new Color(105, 98, 187, 38)));
                layer.fillRect(0, 0, width, height);
            }
            layer.setClip(original);

            int shine = material == Material.SELECTION ? 155 : 85;
            layer.setPaint(new LinearGradientPaint(0, 0, width, height,
                    new float[]{0, .37f, .72f, 1}, new Color[]{
                    new Color(208, 255, 249, shine), new Color(155, 203, 242, 24),
                    new Color(168, 185, 229, 42), new Color(212, 219, 255, shine)}));
            layer.draw(shape);
        } finally {
            layer.dispose();
        }
    }
}
