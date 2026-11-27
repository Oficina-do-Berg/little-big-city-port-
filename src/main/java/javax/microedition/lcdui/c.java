package javax.microedition.lcdui;

import javax.microedition.khronos.opengles.GL10;
import java.lang.reflect.Method;
import java.util.ArrayList;

public abstract class c extends q {
    private static int screenW = 800;
    private static int screenH = 480;
    private static int offsetX = 0;
    private static int offsetY = 0;
    private static float scaleX = 1.0F;
    private static float scaleY = 1.0F;

    public static c aoP = null;
    public static int aoQ = 2;
    public static int aoX = 2;

    public boolean aoW = true;
    public boolean aoY = false;
    public ArrayList<Boolean> aoZ = new ArrayList<>();
    private Method setPointerMethod;
    private boolean pointerMethodResolved = false;

    public c() {
        aoP = this;
    }

    public static void X(boolean filter) {
    }

    public static void Z(boolean flag) {
    }

    public static void bI(int w, int h) {
        screenW = w;
        screenH = h;
    }

    public static void fM(int code) {
    }

    public static void fN(int code) {
    }

    public static float getScaleX() {
        return scaleX;
    }

    public static float getScaleY() {
        return scaleY;
    }

    public static void setScale(float sx, float sy) {
        scaleX = sx;
        scaleY = sy;
    }

    public static void p(int ox, int oy, int a, int b) {
        offsetX = ox;
        offsetY = oy;
    }

    public static int rG() {
        return offsetX;
    }

    public static int rH() {
        return offsetY;
    }

    protected void H(int x, int y) {
    }

    protected void I(int x, int y) {
    }

    protected void J(int x, int y) {
    }

    @Override
    public void W(boolean hasFocus) {
    }

    @Override
    public void Y(boolean active) {
        this.aoW = active;
        if (active) {
            bV();
        } else {
            bU();
        }
    }

    @Override
    public void a(GL10 gl) {
    }

    protected void aw(int keyCode) {
    }

    protected void ax(int keyCode) {
    }

    @Override
    public final void bH(int w, int h) {
        t(w, h);
    }

    public void bU() {
    }

    public void bV() {
    }

    @Override
    public void bZ() {
    }

    @Override
    public void ca() {
    }

    protected void dL() {
    }

    @Override
    public final int getHeight() {
        return screenH;
    }

    @Override
    public final int getWidth() {
        return screenW;
    }

    public final void rK() {
    }

    @Override
    protected void t(int w, int h) {
    }

    private void selectPointer(int pointerId) {
        if (!pointerMethodResolved) {
            pointerMethodResolved = true;
            Class<?> cls = this.getClass();
            while (cls != null && cls != Object.class) {
                try {
                    Method m = cls.getDeclaredMethod("Pointer_SetCurrentPointer", int.class);
                    m.setAccessible(true);
                    this.setPointerMethod = m;
                    break;
                } catch (NoSuchMethodException ignored) {
                    cls = cls.getSuperclass();
                }
            }
        }
        if (this.setPointerMethod != null) {
            try {
                this.setPointerMethod.invoke(this, pointerId);
            } catch (Exception ignored) {
            }
        }
    }

    public synchronized void pcPointerDown(int pointerId, int gx, int gy) {
        selectPointer(pointerId);
        I(gx, gy);
    }

    public synchronized void pcPointerMove(int pointerId, int gx, int gy) {
        selectPointer(pointerId);
        J(gx, gy);
    }

    public synchronized void pcPointerUp(int pointerId, int gx, int gy) {
        selectPointer(pointerId);
        H(gx, gy);
    }

    public synchronized void pcKeyDown(int gameKeyCode) {
        aw(gameKeyCode);
    }

    public synchronized void pcKeyUp(int gameKeyCode) {
        ax(gameKeyCode);
    }
}
