package javax.microedition.lcdui;

import lbc.pc.RenderViewport;

import javax.microedition.khronos.opengles.GL10;
import java.util.ArrayList;

public abstract class q {
    public ArrayList<l> apv = new ArrayList<>();
    public m apw;

    public void W(boolean hasFocus) {
    }

    public void Y(boolean active) {
    }

    public void a(GL10 gl) {
    }

    public void a(l cmd) {
        this.apv.add(cmd);
    }

    public final void a(m listener) {
        this.apw = listener;
    }

    public void bH(int width, int height) {
    }

    public void bZ() {
    }

    public final void c(l cmd) {
        this.apv.remove(cmd);
    }

    public void ca() {
    }

    public int getHeight() {
        return RenderViewport.getViewH();
    }

    public int getWidth() {
        return RenderViewport.getViewW();
    }

    public final void postInvalidate() {
    }

    protected void t(int width, int height) {
    }
}
