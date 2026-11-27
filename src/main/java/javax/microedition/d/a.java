package javax.microedition.d;

import lbc.pc.ProjectPaths;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public final class a {
    private static final int MAGIC = 0x4C424353; // "LBCS"
    private static final Map<String, a> OPEN_STORES = new ConcurrentHashMap<>();

    private final String storeName;
    private final Path filePath;
    private final List<byte[]> records = new ArrayList<>();

    private a(String name, Path filePath) {
        this.storeName = name;
        this.filePath = filePath;
    }

    private static String sanitizeName(String raw) {
        return raw.replace('/', 'S').replace('\\', 'S').replace(':', '_');
    }

    public static synchronized a f(String name, boolean createIfNecessary) throws b {
        String safe = sanitizeName(name);
        a cached = OPEN_STORES.get(safe);
        if (cached != null) {
            return cached;
        }
        Path file = ProjectPaths.SAVES_DIR.resolve(safe + ".rms");
        if (!Files.exists(file)) {
            if (!createIfNecessary) {
                throw new d();
            }
            a created = new a(safe, file);
            created.persist();
            OPEN_STORES.put(safe, created);
            return created;
        }
        a loaded = new a(safe, file);
        loaded.load();
        OPEN_STORES.put(safe, loaded);
        return loaded;
    }

    public static synchronized void eA(String name) throws b {
        String safe = sanitizeName(name);
        OPEN_STORES.remove(safe);
        Path file = ProjectPaths.SAVES_DIR.resolve(safe + ".rms");
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new b(e.getMessage());
        }
    }

    public static synchronized void deleteAllSaves() {
        OPEN_STORES.clear();
        try (Stream<Path> stream = Files.list(ProjectPaths.SAVES_DIR)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".rms"))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }

    public static void sw() {
        // closeRecordStore: data is already persisted atomically on every write
    }

    public synchronized int sx() {
        return records.size();
    }

    public synchronized int h(byte[] data, int offset, int numBytes) throws b {
        byte[] copy = (data == null || numBytes <= 0)
                ? new byte[0]
                : Arrays.copyOfRange(data, offset, offset + numBytes);
        records.add(copy);
        persist();
        return records.size(); // 1-based record ID
    }

    public synchronized void b(int recordId, byte[] data, int offset, int numBytes) throws b {
        if (recordId < 1) {
            return;
        }
        byte[] copy = (data == null || numBytes <= 0)
                ? new byte[0]
                : Arrays.copyOfRange(data, offset, offset + numBytes);
        while (records.size() < recordId) {
            records.add(new byte[0]);
        }
        records.set(recordId - 1, copy);
        persist();
    }

    public synchronized int fU(int recordId) throws b {
        if (recordId < 1 || recordId > records.size()) {
            throw new d();
        }
        byte[] rec = records.get(recordId - 1);
        return rec != null ? rec.length : 0;
    }

    public synchronized byte[] fV(int recordId) throws b {
        if (recordId < 1 || recordId > records.size()) {
            return null;
        }
        byte[] rec = records.get(recordId - 1);
        return rec != null ? Arrays.copyOf(rec, rec.length) : null;
    }

    private void load() throws b {
        records.clear();
        try (DataInputStream dis = new DataInputStream(Files.newInputStream(filePath))) {
            int magic = dis.readInt();
            if (magic != MAGIC) {
                throw new b("Invalid save file header: " + storeName);
            }
            int count = dis.readInt();
            for (int i = 0; i < count; i++) {
                int len = dis.readInt();
                if (len < 0) {
                    records.add(null);
                } else {
                    byte[] buf = new byte[len];
                    dis.readFully(buf);
                    records.add(buf);
                }
            }
        } catch (IOException ex) {
            throw new b(ex.getMessage());
        }
    }

    private void persist() throws b {
        try {
            Files.createDirectories(ProjectPaths.SAVES_DIR);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            try (DataOutputStream dos = new DataOutputStream(bos)) {
                dos.writeInt(MAGIC);
                dos.writeInt(records.size());
                for (byte[] rec : records) {
                    if (rec == null) {
                        dos.writeInt(-1);
                    } else {
                        dos.writeInt(rec.length);
                        dos.write(rec);
                    }
                }
            }
            Path tmp = ProjectPaths.SAVES_DIR.resolve(storeName + ".rms.tmp");
            Files.write(tmp, bos.toByteArray());
            Files.move(tmp, filePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            throw new b(ex.getMessage());
        }
    }
}
