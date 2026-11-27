package javax.microedition.lcdui;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class r {
    private static final float[] SIZES = new float[]{14.0F, 11.0F, 18.0F};
    private static final Graphics2D METRICS_G2D;
    private static r defaultFont;

    static {
        BufferedImage img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        METRICS_G2D = img.createGraphics();
        METRICS_G2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    private final Font awtFont;
    private final int height;
    private final int ascent;

    private r(int face, int style, int sizeCode) {
        String family = (face & 32) != 0 ? Font.MONOSPACED : Font.SANS_SERIF;
        int awtStyle = Font.PLAIN;
        if ((style & 1) != 0) awtStyle |= Font.BOLD;
        if ((style & 2) != 0) awtStyle |= Font.ITALIC;
        int idx = Math.max(0, Math.min(SIZES.length - 1, sizeCode >> 3));
        this.awtFont = new Font(family, awtStyle, Math.round(SIZES[idx]));
        synchronized (METRICS_G2D) {
            FontMetrics fm = METRICS_G2D.getFontMetrics(this.awtFont);
            this.ascent = fm.getAscent();
            this.height = Math.max(1, fm.getAscent() + fm.getDescent());
        }
    }

    public static r G(int face, int style, int size) {
        if (size != 16 && size != 0 && size != 8) {
            throw new IllegalArgumentException("Invalid font size: " + size);
        }
        if (size == 0 && face == 0 && style == 0) {
            return rU();
        }
        return new r(face, style, size);
    }

    public static r rU() {
        if (defaultFont == null) {
            defaultFont = new r(0, 0, 0);
        }
        return defaultFont;
    }

    public Font getAwtFont() {
        return awtFont;
    }

    public int getAscent() {
        return ascent;
    }

    public int eu(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        synchronized (METRICS_G2D) {
            return METRICS_G2D.getFontMetrics(this.awtFont).stringWidth(text);
        }
    }

    public int getHeight() {
        return height;
    }
}
