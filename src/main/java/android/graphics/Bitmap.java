package android.graphics;

import java.awt.image.BufferedImage;

public final class Bitmap {
    public enum Config {
        ARGB_8888,
        RGB_565
    }

    private final BufferedImage image;

    public Bitmap(BufferedImage image) {
        this.image = image;
    }

    public static Bitmap createBitmap(int width, int height, Config config) {
        int w = Math.max(1, width);
        int h = Math.max(1, height);
        return new Bitmap(new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB));
    }

    public BufferedImage getBufferedImage() {
        return image;
    }

    public int getWidth() {
        return image.getWidth();
    }

    public int getHeight() {
        return image.getHeight();
    }

    public boolean isMutable() {
        return true;
    }

    public void getPixels(int[] pixels, int offset, int stride, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int clampedW = Math.min(width, image.getWidth() - x);
        int clampedH = Math.min(height, image.getHeight() - y);
        if (clampedW > 0 && clampedH > 0) {
            image.getRGB(x, y, clampedW, clampedH, pixels, offset, stride);
        }
    }
}
