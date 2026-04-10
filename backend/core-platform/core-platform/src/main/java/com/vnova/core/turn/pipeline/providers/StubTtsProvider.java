package com.vnova.core.turn.pipeline.providers;

import com.vnova.core.turn.pipeline.TextToSpeechProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.UUID;

/**
 * Stub TTS provider for local development and testing.
 * Generates a minimal WAV file (silence) without calling any external service.
 * Active when no real provider is configured (matchIfMissing = true).
 */
@Component
@ConditionalOnProperty(name = "vnova.tts.provider", havingValue = "stub", matchIfMissing = true)
public class StubTtsProvider implements TextToSpeechProvider {

    private static final Logger log = LoggerFactory.getLogger(StubTtsProvider.class);
    private static final String OUTPUT_DIR = "/tmp/voice-outputs";

    @Override
    public String getProviderName() {
        return "STUB";
    }

    @Override
    public Mono<String> synthesize(String text) {
        return Mono.fromCallable(() -> {
            // Ensure output directory exists
            Files.createDirectories(Paths.get(OUTPUT_DIR));

            // Generate filename
            String audioId = UUID.randomUUID().toString();
            String filename = audioId + "_" + Instant.now().toEpochMilli() + ".wav";
            File audioFile = new File(OUTPUT_DIR, filename);

            // Generate minimal WAV file (44.1kHz, mono, 16-bit PCM silence, ~1 second)
            byte[] wavHeader = generateWavHeader(44100, 1, 16, 44100);
            byte[] silence = new byte[44100 * 2]; // 1 second of silence at 16-bit

            try (FileOutputStream fos = new FileOutputStream(audioFile)) {
                fos.write(wavHeader);
                fos.write(silence);
            } catch (IOException e) {
                log.error("Failed to generate stub audio file: {}", filename, e);
                throw new IOException("Failed to generate audio", e);
            }

            String filePath = audioFile.getAbsolutePath();
            double sizeMb = audioFile.length() / (1024.0 * 1024.0);

            log.warn("TTS stub provider invoked — generated silence | text_length={} | file={} | size={}MB",
                    text.length(), filename, String.format("%.2f", sizeMb));

            return filePath;
        });
    }

    /**
     * Generates a minimal WAV file header for the given parameters.
     * Format: PCM, mono/stereo, 16-bit samples.
     */
    private byte[] generateWavHeader(int sampleRate, int channels, int bitsPerSample, int dataSize) {
        byte[] header = new byte[44];
        int byteRate = sampleRate * channels * bitsPerSample / 8;
        int blockAlign = channels * bitsPerSample / 8;

        // RIFF chunk descriptor
        header[0] = 'R';
        header[1] = 'I';
        header[2] = 'F';
        header[3] = 'F';
        int fileSizeMinusEight = dataSize + 36;
        header[4] = (byte) (fileSizeMinusEight & 0xFF);
        header[5] = (byte) ((fileSizeMinusEight >> 8) & 0xFF);
        header[6] = (byte) ((fileSizeMinusEight >> 16) & 0xFF);
        header[7] = (byte) ((fileSizeMinusEight >> 24) & 0xFF);
        header[8] = 'W';
        header[9] = 'A';
        header[10] = 'V';
        header[11] = 'E';

        // fmt sub-chunk
        header[12] = 'f';
        header[13] = 'm';
        header[14] = 't';
        header[15] = ' ';
        header[16] = 16; // Subchunk1Size
        header[17] = 0;
        header[18] = 0;
        header[19] = 0;
        header[20] = 1; // AudioFormat (PCM)
        header[21] = 0;
        header[22] = (byte) channels; // NumChannels
        header[23] = 0;
        // Sample rate
        header[24] = (byte) (sampleRate & 0xFF);
        header[25] = (byte) ((sampleRate >> 8) & 0xFF);
        header[26] = (byte) ((sampleRate >> 16) & 0xFF);
        header[27] = (byte) ((sampleRate >> 24) & 0xFF);
        // Byte rate
        header[28] = (byte) (byteRate & 0xFF);
        header[29] = (byte) ((byteRate >> 8) & 0xFF);
        header[30] = (byte) ((byteRate >> 16) & 0xFF);
        header[31] = (byte) ((byteRate >> 24) & 0xFF);
        // Block align
        header[32] = (byte) blockAlign;
        header[33] = 0;
        // Bits per sample
        header[34] = (byte) bitsPerSample;
        header[35] = 0;

        // data sub-chunk
        header[36] = 'd';
        header[37] = 'a';
        header[38] = 't';
        header[39] = 'a';
        header[40] = (byte) (dataSize & 0xFF);
        header[41] = (byte) ((dataSize >> 8) & 0xFF);
        header[42] = (byte) ((dataSize >> 16) & 0xFF);
        header[43] = (byte) ((dataSize >> 24) & 0xFF);

        return header;
    }
}
