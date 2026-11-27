package javax.microedition.lcdui;

public final class o {
    private static q currentDisplayable;
    private static o instance;
    public javax.microedition.c.e midlet;

    public static o b(javax.microedition.c.e midlet) {
        if (instance == null) {
            instance = new o();
        }
        instance.midlet = midlet;
        return instance;
    }

    public static q rR() {
        return currentDisplayable;
    }

    public q rS() {
        return currentDisplayable;
    }

    public void a(q displayable) {
        if (displayable != null) {
            currentDisplayable = displayable;
            if (midlet != null) {
                midlet.asd = displayable;
            }
        }
    }
}
