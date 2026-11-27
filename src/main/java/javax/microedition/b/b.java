package javax.microedition.b;

import android.support.v4.a.ax;
import lbc.pc.AudioEngine;
import org.lwjgl.openal.AL10;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Proxy;

public final class b {
    private static Class<?> VOL_CTRL_IFACE;
    private static Class<?> PAN_CTRL_IFACE;

    static {
        try {
            VOL_CTRL_IFACE = Class.forName("javax.microedition.b.a.b");
            PAN_CTRL_IFACE = Class.forName("javax.microedition.b.a.a");
        } catch (ClassNotFoundException ignored) {
        }
    }

    private b() {
    }

    public static void aa(boolean useSoundPool) {
    }

    public static void fQ(int maxStreams) {
    }

    public static c j(InputStream stream) {
        byte[] raw = readAll(stream);
        return new PcPlayer(raw);
    }

    private static byte[] readAll(InputStream in) {
        if (in == null) {
            return new byte[0];
        }
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(8192);
            byte[] buf = new byte[4096];
            int r;
            while ((r = in.read(buf)) >= 0) {
                bos.write(buf, 0, r);
            }
            return bos.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    private static final class PcPlayer implements a, c, ax {
        private final byte[] rawBytes;
        private final boolean isMidi;
        private final ax controlProxy;
        private int alBuffer = 0;
        private int alSource = 0;
        private AudioEngine.MidiTrackHandle midiHandle;
        private int state = 200; // REALIZED
        private boolean looping = false;
        private int volume = 100;
        private int pan = 0;

        PcPlayer(byte[] rawBytes) {
            this.rawBytes = rawBytes;
            this.isMidi = rawBytes.length >= 4
                    && rawBytes[0] == 'M' && rawBytes[1] == 'T' && rawBytes[2] == 'h' && rawBytes[3] == 'd';
            this.controlProxy = createControlProxy();
        }

        private ax createControlProxy() {
            if (VOL_CTRL_IFACE == null || PAN_CTRL_IFACE == null) {
                return this;
            }
            return (ax) Proxy.newProxyInstance(
                    PcPlayer.class.getClassLoader(),
                    new Class<?>[]{VOL_CTRL_IFACE, PAN_CTRL_IFACE, ax.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "fS" -> setVolumeLevel((Integer) args[0]);
                        case "getLevel" -> volume;
                        case "fT" -> setPanLevel((Integer) args[0]);
                        case "sk" -> pan;
                        default -> null;
                    }
            );
        }

        @Override
        public ax ew(String controlType) {
            return controlProxy;
        }

        private int setVolumeLevel(int level) {
            this.volume = Math.max(0, Math.min(100, level));
            if (alSource != 0 && AudioEngine.isInitialized()) {
                AL10.alSourcef(alSource, AL10.AL_GAIN, this.volume / 100.0f);
            }
            if (midiHandle != null) {
                midiHandle.setVolume(this.volume);
            }
            return this.volume;
        }

        private int setPanLevel(int panValue) {
            this.pan = Math.max(-100, Math.min(100, panValue));
            return this.pan;
        }

        @Override
        public void I(int a, int b, int c) {
        }

        @Override
        public synchronized void sh() {
            if (state == 0 || state >= 300) return;
            if (isMidi) {
                if (midiHandle == null) {
                    try {
                        midiHandle = new AudioEngine.MidiTrackHandle(rawBytes);
                        midiHandle.setVolume(volume);
                        midiHandle.setLooping(looping);
                    } catch (Throwable ignored) {
                    }
                }
            } else if (AudioEngine.isInitialized() && alBuffer == 0) {
                alBuffer = AudioEngine.decodeToAlBuffer(rawBytes);
                if (alBuffer != 0) {
                    alSource = AL10.alGenSources();
                    AL10.alSourcei(alSource, AL10.AL_BUFFER, alBuffer);
                    AL10.alSourcef(alSource, AL10.AL_GAIN, volume / 100.0f);
                    AL10.alSourcei(alSource, AL10.AL_LOOPING, looping ? AL10.AL_TRUE : AL10.AL_FALSE);
                }
            }
            state = 300;
        }

        @Override
        public synchronized void fR(int loopCount) {
            this.looping = (loopCount == -1 || loopCount > 1);
            if (alSource != 0 && AudioEngine.isInitialized()) {
                AL10.alSourcei(alSource, AL10.AL_LOOPING, this.looping ? AL10.AL_TRUE : AL10.AL_FALSE);
            }
            if (midiHandle != null) {
                midiHandle.setLooping(this.looping);
            }
        }

        @Override
        public synchronized void start() {
            if (state == 0) return;
            if (state < 300) {
                sh();
            }
            if (isMidi) {
                if (midiHandle != null) {
                    midiHandle.setLooping(looping);
                    midiHandle.setVolume(volume);
                    midiHandle.start();
                }
            } else if (alSource != 0 && AudioEngine.isInitialized()) {
                AL10.alSourcei(alSource, AL10.AL_LOOPING, looping ? AL10.AL_TRUE : AL10.AL_FALSE);
                AL10.alSourcef(alSource, AL10.AL_GAIN, volume / 100.0f);
                AL10.alSourcePlay(alSource);
            }
            state = 400;
        }

        @Override
        public synchronized void stop() {
            if (state == 0) return;
            if (isMidi && midiHandle != null) {
                midiHandle.stop();
            } else if (alSource != 0 && AudioEngine.isInitialized()) {
                AL10.alSourceStop(alSource);
                AL10.alSourceRewind(alSource);
            }
            if (state == 400) {
                state = 300;
            }
        }

        @Override
        public synchronized int getState() {
            if (state == 400 && !looping) {
                if (isMidi) {
                    if (midiHandle == null || !midiHandle.isRunning()) {
                        state = 300;
                    }
                } else if (alSource != 0 && AudioEngine.isInitialized()) {
                    int alState = AL10.alGetSourcei(alSource, AL10.AL_SOURCE_STATE);
                    if (alState != AL10.AL_PLAYING) {
                        state = 300;
                    }
                }
            }
            return state;
        }

        @Override
        public synchronized long j(long mediaTime) {
            if (isMidi && midiHandle != null) {
                midiHandle.seekZero();
            } else if (alSource != 0 && AudioEngine.isInitialized()) {
                AL10.alSourceRewind(alSource);
            }
            return 0L;
        }

        @Override
        public synchronized long sj() {
            if (isMidi && midiHandle != null) {
                return midiHandle.getPositionMs();
            }
            return 0L;
        }

        @Override
        public synchronized void si() {
            releaseResources();
            if (state != 0) {
                state = 200;
            }
        }

        @Override
        public synchronized void close() {
            releaseResources();
            state = 0;
        }

        private void releaseResources() {
            if (midiHandle != null) {
                midiHandle.close();
                midiHandle = null;
            }
            if (AudioEngine.isInitialized()) {
                if (alSource != 0) {
                    try {
                        AL10.alSourceStop(alSource);
                        AL10.alDeleteSources(alSource);
                    } catch (Throwable ignored) {
                    }
                    alSource = 0;
                }
                if (alBuffer != 0) {
                    try {
                        AL10.alDeleteBuffers(alBuffer);
                    } catch (Throwable ignored) {
                    }
                    alBuffer = 0;
                }
            }
        }
    }
}
