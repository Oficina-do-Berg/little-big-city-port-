package javax.microedition.lcdui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class ad {
    private final BufferedImage targetImage;
    private final Graphics2D g2d;
    private r currentFont;
    private Color currentColor = Color.WHITE;

    public ad() {
        this.targetImage = null;
        this.g2d = null;
        this.currentFont = r.rU();
    }

    public ad(int textureId) {
        this.targetImage = null;
        this.g2d = null;
        this.currentFont = r.rU();
    }

    public ad(BufferedImage targetImage) {
        this.targetImage = targetImage;
        this.g2d = targetImage.createGraphics();
        this.g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        this.g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        this.currentFont = r.rU();
        this.g2d.setFont(this.currentFont.getAwtFont());
        this.g2d.setColor(this.currentColor);
    }

    public void H(int red, int green, int blue) {
        this.currentColor = new Color(red & 0xFF, green & 0xFF, blue & 0xFF, 255);
        if (this.g2d != null) {
            this.g2d.setColor(this.currentColor);
        }
    }

    public void a(int[] rgbData, int offset, int scanlength, int x, int y, int width, int height, boolean processAlpha) {
        if (this.targetImage == null || rgbData == null || width <= 0 || height <= 0) {
            return;
        }
        if (Math.abs(scanlength) < width) {
            return;
        }
        BufferedImage src = new BufferedImage(width, height, processAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        src.setRGB(0, 0, width, height, rgbData, offset, scanlength);
        this.g2d.setComposite(AlphaComposite.SrcOver);
        this.g2d.drawImage(src, x, y, null);
    }

    public void b(String text, int x, int y, int anchor) {
        if (this.g2d == null || text == null || text.isEmpty()) {
            return;
        }
        this.g2d.setFont(this.currentFont.getAwtFont());
        this.g2d.setColor(this.currentColor);
        this.g2d.setComposite(AlphaComposite.SrcOver);
        this.g2d.drawString(text, 0, this.currentFont.getAscent());
    }

    public void b(r font) {
        this.currentFont = (font != null) ? font : r.rU();
        if (this.g2d != null) {
            this.g2d.setFont(this.currentFont.getAwtFont());
        }
    }

    public r sg() {
        return this.currentFont;
    }
}
