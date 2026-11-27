package android.support.v4.a;

import javax.microedition.khronos.opengles.GL;
import javax.microedition.khronos.opengles.GL10;

public interface n<D> {
    default GL k() {
        return GL10.INSTANCE;
    }

    default int l() {
        return 0;
    }
}
