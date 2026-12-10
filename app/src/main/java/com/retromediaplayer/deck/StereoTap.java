package com.retromediaplayer.deck;

import androidx.media3.common.C;
import androidx.media3.common.audio.BaseAudioProcessor;
import androidx.media3.common.util.UnstableApi;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

@UnstableApi
final class StereoTap extends BaseAudioProcessor {
    record Levels(double left, double right, long time) {}
    volatile Levels levels = new Levels(0, 0, 0);

    @Override
    public AudioFormat onConfigure(AudioFormat format) {
        return format.encoding == C.ENCODING_PCM_16BIT ? format : AudioFormat.NOT_SET;
    }

    @Override
    public void queueInput(ByteBuffer input) {
        int channels = inputAudioFormat.channelCount;
        int stride = channels * Short.BYTES;
        ByteBuffer samples = input.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        double left = 0;
        double right = 0;
        int frames = 0;
        while (samples.remaining() >= stride) {
            int offset = samples.position();
            left += Math.abs((int) samples.getShort(offset));
            right += Math.abs((int) samples.getShort(offset + (channels > 1 ? 2 : 0)));
            frames++;
            samples.position(offset + stride);
        }
        if (frames > 0) {
            levels = new Levels(left / (frames * 32768.0), right / (frames * 32768.0), System.nanoTime());
        }
        replaceOutputBuffer(input.remaining()).put(input).flip();
    }
}
