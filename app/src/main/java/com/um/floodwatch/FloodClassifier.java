package com.um.floodwatch;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.media.ThumbnailUtils;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;

/** FW-20: on-device estimate of visible flood severity (Teachable Machine model). */
public final class FloodClassifier {

    private static final int SIZE = 224;
    private static final float MIN_CONFIDENCE = 0.6f;
    // Same order as the model's labels.txt
    private static final String[] LABELS = {"None", "Low", "Moderate", "Severe"};

    public static final class Result {
        public final String severity;
        public final float confidence;

        Result(String severity, float confidence) {
            this.severity = severity;
            this.confidence = confidence;
        }
    }

    private FloodClassifier() { }

    public static Result classify(Context context, Bitmap photo) throws IOException {
        // Centre-crop to a square and scale pixels to -1..1, as Teachable Machine does
        Bitmap square = ThumbnailUtils.extractThumbnail(photo, SIZE, SIZE)
                .copy(Bitmap.Config.ARGB_8888, false);
        int[] pixels = new int[SIZE * SIZE];
        square.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE);

        ByteBuffer input = ByteBuffer.allocateDirect(SIZE * SIZE * 3 * 4).order(ByteOrder.nativeOrder());
        for (int p : pixels) {
            input.putFloat(((p >> 16) & 0xFF) / 127.5f - 1f);
            input.putFloat(((p >> 8) & 0xFF) / 127.5f - 1f);
            input.putFloat((p & 0xFF) / 127.5f - 1f);
        }
        input.rewind();

        float[][] output = new float[1][LABELS.length];
        try (AssetFileDescriptor file = context.getAssets().openFd("flood_model.tflite");
             FileInputStream stream = new FileInputStream(file.getFileDescriptor());
             Interpreter interpreter = new Interpreter(stream.getChannel().map(
                     FileChannel.MapMode.READ_ONLY, file.getStartOffset(), file.getDeclaredLength()))) {
            interpreter.run(input, output);
        }

        int best = 0;
        for (int i = 1; i < LABELS.length; i++) {
            if (output[0][i] > output[0][best]) best = i;
        }
        float confidence = output[0][best];
        return new Result(confidence < MIN_CONFIDENCE ? "Uncertain" : LABELS[best], confidence);
    }
}
