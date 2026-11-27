package javax.microedition.khronos.opengles;

import android.opengl.GLES20;

public interface GL10 extends GL {
    void glEnable(int cap);

    String glGetString(int name);

    GL10 INSTANCE = new GL10() {
        @Override
        public void glEnable(int cap) {
            GLES20.glEnable(cap);
        }

        @Override
        public String glGetString(int name) {
            return GLES20.glGetString(name);
        }
    };
}
