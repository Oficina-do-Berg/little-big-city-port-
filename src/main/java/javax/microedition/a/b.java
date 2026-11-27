package javax.microedition.a;

import java.io.IOException;

public class b extends IOException {
    public b() {
        super("Offline PC mode");
    }

    public b(String message) {
        super(message);
    }
}
