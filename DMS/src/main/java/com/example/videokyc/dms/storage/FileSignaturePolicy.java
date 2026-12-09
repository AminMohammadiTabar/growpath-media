package com.example.videokyc.dms.storage;

import com.example.videokyc.dms.service.DmsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

/**
 * Validates binary file signatures (magic bytes) to prevent extension spoofing.
 * <p>
 * Supports configurable format restriction via {@link DmsStorageProperties#getAllowedFormats()},
 * defaulting to {@code PDF}, {@code PNG}, {@code JPEG}, {@code MP4}, and {@code WEBM}.
 */
@Component
@EnableConfigurationProperties(DmsStorageProperties.class)
public class FileSignaturePolicy {

    private static final byte[] PDF_MAGIC = new byte[]{'%', 'P', 'D', 'F', '-'};
    private static final byte[] PNG_MAGIC = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG_MAGIC = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] FTYP_MAGIC = new byte[]{'f', 't', 'y', 'p'};
    private static final byte[] WEBM_MAGIC = new byte[]{0x1A, 0x45, (byte) 0xDF, (byte) 0xA3};
    private static final byte[] GIF87_MAGIC = new byte[]{'G', 'I', 'F', '8', '7', 'a'};
    private static final byte[] GIF89_MAGIC = new byte[]{'G', 'I', 'F', '8', '9', 'a'};
    private static final byte[] RIFF_MAGIC = new byte[]{'R', 'I', 'F', 'F'};
    private static final byte[] WEBP_MAGIC = new byte[]{'W', 'E', 'B', 'P'};
    private static final byte[] WAVE_MAGIC = new byte[]{'W', 'A', 'V', 'E'};

    private final Set<MediaFormat> allowedFormats;

    public FileSignaturePolicy() {
        this.allowedFormats = EnumSet.of(
                MediaFormat.PDF, MediaFormat.PNG, MediaFormat.JPEG, MediaFormat.MP4, MediaFormat.WEBM);
    }

    @Autowired
    public FileSignaturePolicy(DmsStorageProperties properties) {
        this(properties.getAllowedFormats());
    }

    public FileSignaturePolicy(Set<MediaFormat> allowedFormats) {
        if (allowedFormats == null || allowedFormats.isEmpty()) {
            throw new IllegalArgumentException("At least one allowed media format must be configured");
        }
        this.allowedFormats = Set.copyOf(allowedFormats);
    }

    public record DetectedType(String contentType, String extension) {}

    /**
     * Inspects the file header and returns verified media type metadata.
     * Throws {@link HttpStatus#UNSUPPORTED_MEDIA_TYPE} if magic bytes do not match an allowed format.
     *
     * @param header initial bytes of the file (at least 4 bytes required)
     * @param originalFilename client-supplied original filename
     * @param declaredContentType client-supplied MIME content type
     * @return validated DetectedType with canonical MIME type and safe extension
     */
    public DetectedType validate(byte[] header, String originalFilename, String declaredContentType) {
        if (header == null || header.length < 4) {
            throw new DmsException(HttpStatus.BAD_REQUEST, "File is too short or empty");
        }

        MediaFormat format = detectFormat(header);
        if (format == null || !allowedFormats.contains(format)) {
            throw new DmsException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Unsupported file format or invalid file signature");
        }

        return new DetectedType(format.contentType(), format.extension());
    }

    /**
     * Detects media type from header bytes without throwing exceptions (respecting allowed formats).
     */
    public DetectedType detect(byte[] header) {
        MediaFormat format = detectFormat(header);
        if (format == null || !allowedFormats.contains(format)) {
            return null;
        }
        return new DetectedType(format.contentType(), format.extension());
    }

    private static MediaFormat detectFormat(byte[] header) {
        if (header == null || header.length < 4) {
            return null;
        }
        if (startsWith(header, PDF_MAGIC)) {
            return MediaFormat.PDF;
        }
        if (startsWith(header, PNG_MAGIC)) {
            return MediaFormat.PNG;
        }
        if (startsWith(header, JPEG_MAGIC)) {
            return MediaFormat.JPEG;
        }
        if (isMp4(header)) {
            return MediaFormat.MP4;
        }
        if (startsWith(header, WEBM_MAGIC)) {
            return MediaFormat.WEBM;
        }
        if (startsWith(header, GIF87_MAGIC) || startsWith(header, GIF89_MAGIC)) {
            return MediaFormat.GIF;
        }
        if (hasRiffSubType(header, WEBP_MAGIC)) {
            return MediaFormat.WEBP;
        }
        if (hasRiffSubType(header, WAVE_MAGIC)) {
            return MediaFormat.WAV;
        }
        return null;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) return false;
        }
        return true;
    }

    private static boolean hasRiffSubType(byte[] data, byte[] fourCc) {
        if (data.length < 12 || !startsWith(data, RIFF_MAGIC)) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            if (data[8 + i] != fourCc[i]) return false;
        }
        return true;
    }

    private static boolean isMp4(byte[] data) {
        if (data.length < 8) return false;
        return data[4] == FTYP_MAGIC[0] && data[5] == FTYP_MAGIC[1] &&
               data[6] == FTYP_MAGIC[2] && data[7] == FTYP_MAGIC[3];
    }
}
