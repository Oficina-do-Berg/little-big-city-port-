package javax.microedition.lcdui;

public final class l {
    private final int type;
    public int apo = 0;
    public String label;
    private final int priority;

    public l(String label, int type, int priority) {
        this.label = label;
        this.type = type;
        this.priority = 1;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof l other) {
            return other.type == this.type
                    && other.priority == this.priority
                    && this.label != null
                    && this.label.equals(other.label);
        }
        return false;
    }

    public String getLabel() {
        return this.label;
    }

    public int rQ() {
        return this.type;
    }
}
