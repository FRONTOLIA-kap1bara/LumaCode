package io.lumacode;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/** The toolbar owns its backdrop. No editor or desktop pixels enter the lens. */
@SuppressWarnings("serial")
final class GlassToolbar extends JPanel {
    private static final int HEIGHT = 84;
    private static final int INSET = 15;
    private static final int BASE = 0x171D27;
    private static final int LIGHT = 0xEEFAFF;
    private final JPanel commands;
    private BufferedImage surface;

    GlassToolbar(JPanel commands) {
        super(null);
        this.commands = commands;
        commands.setOpaque(false);
        add(commands);
        setPreferredSize(new Dimension(0, HEIGHT));
        setBackground(new Color(BASE));
    }

    @Override public void doLayout() {
        int width = Math.min(getWidth() - 32, 848);
        commands.setBounds((getWidth() - width) / 2, INSET, width, getHeight() - 2 * INSET);
    }

    @Override protected void paintComponent(Graphics g) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;
        if (GlassSurface.isOpaqueMode() || width > 8192 || width < 128 || height < HEIGHT) {
            super.paintComponent(g);
            g.setColor(new Color(0x293747));
            g.fillRoundRect(commands.getX(), commands.getY(), commands.getWidth(), commands.getHeight(), 38, 38);
            return;
        }
        if (surface == null || surface.getWidth() != width || surface.getHeight() != height) {
            surface = render(width, height, commands.getBounds());
        }
        g.drawImage(surface, 0, 0, null);
    }

    private static BufferedImage render(int width, int height, Rectangle bar) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        backdrop(pixels, width, height);
        int[] source = pixels.clone();
        int radius = 24;
        double halfWidth = bar.width / 2.0 - radius;
        double halfHeight = bar.height / 2.0 - radius;
        for (int y = 0; y < height; y++) {
            double dy = y + .5 - bar.getCenterY();
            double qy = Math.abs(dy) - halfHeight;
            for (int x = Math.max(0, bar.x - 12); x < Math.min(width, bar.x + bar.width + 12); x++) {
                double dx = x + .5 - bar.getCenterX();
                double qx = Math.abs(dx) - halfWidth;
                // Signed distance to a rounded rectangle and the outward normal on its bevel.
                double vx = Math.max(0, qx);
                double vy = Math.max(0, qy);
                double length = Math.sqrt(vx * vx + vy * vy);
                double depth = radius - length - Math.min(0, Math.max(qx, qy));
                int i = y * width + x;
                if (depth < 0) {
                    double shadow = Math.max(0, 1 + depth / 12);
                    pixels[i] = mix(source[i], 0x030913, shadow * shadow * (dy > 0 ? .68 : .26));
                    continue;
                }

                double nx = length == 0 ? 0 : Math.copySign(vx / length, dx);
                double ny = length == 0 ? 0 : Math.copySign(vy / length, dy);
                double bevel = Math.max(0, 1 - depth / 8);
                double offset = 10 * bevel * bevel;
                int sampleX = x + (int) Math.round(nx * offset);
                int sampleY = y + (int) Math.round(ny * offset);
                int sample = sampleY * width + sampleX;
                int softened = diffuse(source, sample, width);
                int transmitted = mix(softened, source[sample], bevel);
                int glass = mix(transmitted, 0x213048, .39 - .24 * bevel);
                glass = mix(glass, LIGHT, .065 - dy * .0017);

                // Two unequal opposing lights. The lower lip catches a narrower reflection.
                double side = dx / bar.width;
                double key = Math.max(0, -nx * .64 - ny * .77);
                double fill = Math.max(0, nx * .74 + ny * .67);
                double light = key * key * (.68 - side) + fill * fill * (.52 + side);
                double rim = Math.max(0, 1.5 - depth);
                double shine = rim * (.15 + light * .78) + bevel * bevel * (.07 + light * .33);
                if (depth > 1 && depth < 5) {
                    double lip = Math.max(0, 1 - Math.abs(depth - 3.4) / 1.6);
                    shine += lip * (.04 + .09 * light);
                }
                glass = mix(glass, LIGHT, Math.min(.94, shine));
                pixels[i] = mix(source[i], glass, Math.min(1, depth + .5));
            }
        }
        return image;
    }

    // Curved folds share a teal-to-indigo palette with the application icon and syntax colors.
    private static void backdrop(int[] pixels, int width, int height) {
        for (int x = 0; x < width; x++) {
            double u = (x - width / 2.0) / Math.min(width - 32, 848);
            double first = 43 - 35 * Math.sin(u * 8.5 + 1.14);
            double second = 42 + 32 * Math.sin(u * 7.2 - .35);
            double fade = Math.clamp(2.25 - Math.abs(u) * 2.65, 0, 1);
            int color = mix(0x35E3C1, 0x917CFF, Math.clamp(u + .5, 0, 1));
            for (int y = 0; y < height; y++) {
                double edge = Math.min(1, Math.min(y, height - 1 - y) / 14.0);
                double a = y - first;
                double b = y - second;
                double ridge = (.13 + .45 * Math.clamp(.5 + a / 3, 0, 1)) / (1 + a * a / 350);
                double fold = (.09 + .30 * Math.clamp(.5 - b / 4, 0, 1)) / (1 + b * b / 620);
                int background = mix(BASE, color, fade * edge * ridge);
                pixels[y * width + x] = mix(background, 0x479DEB, fade * edge * fold);
            }
        }
    }

    private static int diffuse(int[] pixels, int i, int width) {
        int rb = 0;
        int green = 0;
        for (int y = -3; y <= 3; y += 2) {
            for (int x = -3; x <= 3; x += 2) {
                int sample = pixels[i + y * width + x];
                rb += sample & 0xFF00FF;
                green += sample & 0x00FF00;
            }
        }
        return ((rb >>> 4) & 0xFF00FF) | ((green >>> 4) & 0x00FF00);
    }

    private static int mix(int from, int to, double amount) {
        int weight = (int) (amount * 256);
        int rb = (from & 0xFF00FF) * (256 - weight) + (to & 0xFF00FF) * weight;
        int green = (from & 0x00FF00) * (256 - weight) + (to & 0x00FF00) * weight;
        return ((rb >>> 8) & 0xFF00FF) | ((green >>> 8) & 0x00FF00);
    }
}
