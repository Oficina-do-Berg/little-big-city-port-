package lbc.pc;

import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;

import javax.sound.midi.MidiChannel;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequencer;
import javax.sound.midi.Synthesizer;
import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.lwjgl.system.MemoryUtil.NULL;

public final class AudioEngine {
    private static long alcDevice = NULL;
    private static long alcContext = NULL;
    private static boolean initialized = false;
    private static volatile boolean backgroundMuted = false;
    private static volatile boolean muteOnUnfocus = true;
    private static volatile float masterVolume = 1.0f;
    private static final List<MidiTrackHandle> activeMidiTracks = new CopyOnWriteArrayList<>();

    private AudioEngine() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        try {
            alcDevice = ALC10.alcOpenDevice((ByteBuffer) null);
            if (alcDevice != NULL) {
                alcContext = ALC10.alcCreateContext(alcDevice, (IntBuffer) null);
                if (alcContext != NULL) {
                    ALC10.alcMakeContextCurrent(alcContext);
                    ALCCapabilities alcCaps = ALC.createCapabilities(alcDevice);
                    AL.createCapabilities(alcCaps);
                    AL10.alListenerf(AL10.AL_GAIN, getEffectiveGain());
                    initialized = true;
                }
            }
        } catch (Throwable t) {
            System.err.println("[AudioEngine] OpenAL unavailable, continuing silent: " + t.getMessage());
        }
    }

    public static boolean isInitialized() {
        return initialized;
    }

    public static boolean isBackgroundMuted() {
        return backgroundMuted;
    }

    private static float getEffectiveGain() {
        return (backgroundMuted && muteOnUnfocus) ? 0.0f : masterVolume;
    }

    public static void setMuteOnUnfocus(boolean enabled) {
        muteOnUnfocus = enabled;
        applyListenerAndMidiGain();
    }

    public static void setMasterVolume(float volume01) {
        masterVolume = Math.max(0.0f, Math.min(1.0f, volume01));
        applyListenerAndMidiGain();
    }

    public static float getMasterVolume() {
        return masterVolume;
    }

    public static void setBackgroundMuted(boolean muted) {
        backgroundMuted = muted;
        applyListenerAndMidiGain();
    }

    private static void applyListenerAndMidiGain() {
        if (initialized) {
            try {
                AL10.alListenerf(AL10.AL_GAIN, getEffectiveGain());
            } catch (Throwable ignored) {
            }
        }
        for (MidiTrackHandle h : activeMidiTracks) {
            h.applyEffectiveVolume();
        }
    }

    public static void registerMidi(MidiTrackHandle handle) {
        activeMidiTracks.add(handle);
    }

    public static void unregisterMidi(MidiTrackHandle handle) {
        activeMidiTracks.remove(handle);
    }

    public static int decodeToAlBuffer(byte[] rawBytes) {
        if (!initialized || rawBytes == null || rawBytes.length < 4) {
            return 0;
        }
        // OGG Vorbis: "OggS"
        if (rawBytes[0] == 'O' && rawBytes[1] == 'g' && rawBytes[2] == 'g' && rawBytes[3] == 'S') {
            ByteBuffer encoded = BufferUtils.createByteBuffer(rawBytes.length);
            encoded.put(rawBytes).flip();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer channels = stack.mallocInt(1);
                IntBuffer sampleRate = stack.mallocInt(1);
                ShortBuffer pcm = STBVorbis.stb_vorbis_decode_memory(encoded, channels, sampleRate);
                if (pcm == null) {
                    return 0;
                }
                int ch = channels.get(0);
                int sr = sampleRate.get(0);
                int format = (ch == 1) ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16;
                int buffer = AL10.alGenBuffers();
                AL10.alBufferData(buffer, format, pcm, sr);
                org.lwjgl.system.libc.LibCStdlib.free(pcm);
                return buffer;
            } catch (Throwable t) {
                return 0;
            }
        }
        // RIFF WAV: "RIFF"
        if (rawBytes[0] == 'R' && rawBytes[1] == 'I' && rawBytes[2] == 'F' && rawBytes[3] == 'F' && rawBytes.length > 44) {
            try {
                int channels = (rawBytes[22] & 0xFF) | ((rawBytes[23] & 0xFF) << 8);
                int sampleRate = (rawBytes[24] & 0xFF) | ((rawBytes[25] & 0xFF) << 8)
                        | ((rawBytes[26] & 0xFF) << 16) | ((rawBytes[27] & 0xFF) << 24);
                int bitsPerSample = (rawBytes[34] & 0xFF) | ((rawBytes[35] & 0xFF) << 8);
                int pos = 12;
                while (pos + 8 <= rawBytes.length) {
                    int chunkSize = (rawBytes[pos + 4] & 0xFF) | ((rawBytes[pos + 5] & 0xFF) << 8)
                            | ((rawBytes[pos + 6] & 0xFF) << 16) | ((rawBytes[pos + 7] & 0xFF) << 24);
                    if (rawBytes[pos] == 'd' && rawBytes[pos + 1] == 'a' && rawBytes[pos + 2] == 't' && rawBytes[pos + 3] == 'a') {
                        int dataStart = pos + 8;
                        int len = Math.min(chunkSize, rawBytes.length - dataStart);
                        ByteBuffer pcm = BufferUtils.createByteBuffer(len);
                        pcm.put(rawBytes, dataStart, len).flip();
                        int format = (channels == 1)
                                ? (bitsPerSample == 8 ? AL10.AL_FORMAT_MONO8 : AL10.AL_FORMAT_MONO16)
                                : (bitsPerSample == 8 ? AL10.AL_FORMAT_STEREO8 : AL10.AL_FORMAT_STEREO16);
                        int buffer = AL10.alGenBuffers();
                        AL10.alBufferData(buffer, format, pcm, sampleRate);
                        return buffer;
                    }
                    pos += 8 + chunkSize + (chunkSize & 1);
                }
            } catch (Throwable ignored) {
            }
        }
        return 0;
    }

    public static synchronized void shutdown() {
        for (MidiTrackHandle h : activeMidiTracks) {
            h.close();
        }
        activeMidiTracks.clear();
        if (initialized) {
            try {
                ALC10.alcMakeContextCurrent(NULL);
                if (alcContext != NULL) ALC10.alcDestroyContext(alcContext);
                if (alcDevice != NULL) ALC10.alcCloseDevice(alcDevice);
            } catch (Throwable ignored) {
            }
            initialized = false;
        }
    }

    public static final class MidiTrackHandle {
        private Sequencer sequencer;
        private Synthesizer synth;
        private int volumeLevel = 100;

        public MidiTrackHandle(byte[] midiBytes) throws Exception {
            this.sequencer = MidiSystem.getSequencer(false);
            this.synth = MidiSystem.getSynthesizer();
            this.synth.open();
            this.sequencer.open();
            this.sequencer.getTransmitter().setReceiver(this.synth.getReceiver());
            this.sequencer.setSequence(new ByteArrayInputStream(midiBytes));
            registerMidi(this);
            applyEffectiveVolume();
        }

        public void setLooping(boolean loop) {
            if (sequencer != null && sequencer.isOpen()) {
                sequencer.setLoopCount(loop ? Sequencer.LOOP_CONTINUOUSLY : 0);
            }
        }

        public void setVolume(int level) {
            this.volumeLevel = Math.max(0, Math.min(100, level));
            applyEffectiveVolume();
        }

        public int getVolume() {
            return volumeLevel;
        }

        public void applyEffectiveVolume() {
            if (synth == null || !synth.isOpen()) return;
            float gain = getEffectiveGain();
            int midiVol = (int) Math.round(volumeLevel * gain * 127.0 / 100.0);
            MidiChannel[] channels = synth.getChannels();
            if (channels != null) {
                for (MidiChannel ch : channels) {
                    if (ch != null) ch.controlChange(7, midiVol);
                }
            }
        }

        public void start() {
            if (sequencer != null && sequencer.isOpen()) {
                applyEffectiveVolume();
                sequencer.start();
            }
        }

        public void stop() {
            if (sequencer != null && sequencer.isOpen()) {
                sequencer.stop();
                sequencer.setMicrosecondPosition(0);
            }
        }

        public void seekZero() {
            if (sequencer != null && sequencer.isOpen()) {
                sequencer.setMicrosecondPosition(0);
            }
        }

        public long getPositionMs() {
            if (sequencer != null && sequencer.isOpen()) {
                return sequencer.getMicrosecondPosition() / 1000L;
            }
            return 0L;
        }

        public boolean isRunning() {
            return sequencer != null && sequencer.isOpen() && sequencer.isRunning();
        }

        public void close() {
            unregisterMidi(this);
            try {
                if (sequencer != null && sequencer.isOpen()) sequencer.close();
            } catch (Throwable ignored) {
            }
            try {
                if (synth != null && synth.isOpen()) synth.close();
            } catch (Throwable ignored) {
            }
            sequencer = null;
            synth = null;
        }
    }
}
