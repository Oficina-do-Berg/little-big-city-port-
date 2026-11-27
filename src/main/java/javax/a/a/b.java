package javax.a.a;

public class b implements javax.microedition.a.a {
    private String address;

    public b(String address) {
        this.address = address;
    }

    public void a(a msg) {
        // Offline PC mode: never send SMS
    }

    @Override
    public void close() {
    }

    public a eE(String type) {
        return new a() {
            private String addr = address;
            private String payload = "";

            @Override
            public void eD(String text) {
                this.payload = text;
            }

            @Override
            public String getAddress() {
                return addr;
            }

            @Override
            public void setAddress(String a) {
                this.addr = a;
            }

            @Override
            public String sz() {
                return payload;
            }
        };
    }
}
