package javax.microedition.a;

import java.io.IOException;

public interface c extends h {
    long getDate() throws IOException;

    int getHeaderFieldInt(String name, int def) throws IOException;

    int getResponseCode() throws IOException;

    void setRequestMethod(String method) throws IOException;

    void setRequestProperty(String key, String value) throws IOException;
}
