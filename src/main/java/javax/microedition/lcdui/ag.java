package javax.microedition.lcdui;

import android.graphics.Bitmap;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

public final class ag {
    public static boolean aqG = false;
    private final Bitmap bitmap;
    private ad graphics;

    private ag(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    public static ag bK(int width, int height) {
        return new ag(Bitmap.createBitmap(width, height, aqG ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888));
    }

    public static ag i(InputStream stream) throws IOException {
        if (stream == null) {
            throw new IOException("Null image stream");
        }
        BufferedImage decoded = ImageIO.read(stream);
        if (decoded == null) {
            throw new IOException("Failed to decode image stream");
        }
        BufferedImage argb = new BufferedImage(decoded.getWidth(), decoded.getHeight(), BufferedImage.TYPE_INT_ARGB);
        var g = argb.createGraphics();
        g.drawImage(decoded, 0, 0, null);
        g.dispose();
        return new ag(new Bitmap(argb));
    }

    public void a(int[] rgbData, int offset, int scanlength, int x, int y, int width, int height) {
        this.bitmap.getPixels(rgbData, 0, scanlength, 0, 0, width, height);
    }

    public ad iD() {
        if (this.graphics == null) {
            this.graphics = new ad(this.bitmap.getBufferedImage());
        }
        return this.graphics;
    }
}
