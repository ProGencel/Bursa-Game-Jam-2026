package com.kitswiki.overthink.utils;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** Streams existing 24-bit WAVs as 16-bit PCM for the desktop audio backend. */
public final class PcmWavFile extends FileHandle {

    private final FileHandle source;

    public PcmWavFile(FileHandle source) {
        super(source.path(), source.type());
        this.source = source;
    }

    @Override
    public InputStream read() {
        InputStream raw = source.read(8192);
        try {
            AudioInputStream input = AudioSystem.getAudioInputStream(raw);
            AudioFormat original = input.getFormat();
            int channels = original.getChannels();
            int rate = (int) original.getSampleRate();
            int frameSize = channels * 2;
            int bytes = Math.toIntExact(input.getFrameLength() * frameSize);
            AudioFormat pcm = new AudioFormat(rate, 16, channels, true, false);
            AudioInputStream converted = AudioSystem.getAudioInputStream(pcm, input);
            ByteBuffer header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
            header.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(bytes + 36);
            header.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
            header.putShort((short) 1).putShort((short) channels).putInt(rate).putInt(rate * frameSize);
            header.putShort((short) frameSize).putShort((short) 16);
            header.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(bytes);
            return new SequenceInputStream(new ByteArrayInputStream(header.array()), converted);
        } catch(IOException | UnsupportedAudioFileException | RuntimeException error) {
            try { raw.close(); } catch(IOException ignored) {}
            throw new GdxRuntimeException("Could not decode WAV: " + source.path(), error);
        }
    }
}
