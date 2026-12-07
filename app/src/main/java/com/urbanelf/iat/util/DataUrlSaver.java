/*
 * This file is part of Invision Archive Tools (IAT).
 *
 * Copyright (C) 2025 - 2026 Mark Fisher
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see https://www.gnu.org/licenses/.
 */

package com.urbanelf.iat.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;

public final class DataUrlSaver {
    private DataUrlSaver() {
        // Utility class
    }

    public record DataUrlType(String mediaType, String extension) {}

    public static DataUrlType parseType(String dataUrl) {
        requireDataUrl(dataUrl);

        int comma = dataUrl.indexOf(',');
        if (comma < 0) {
            throw new IllegalArgumentException("Malformed data URL: missing comma");
        }

        String metadata = dataUrl.substring(5, comma);
        int semicolon = metadata.indexOf(';');

        String mediaType = (semicolon >= 0
                ? metadata.substring(0, semicolon)
                : metadata).trim().toLowerCase(Locale.ROOT);

        // Default media type for a data URL with no explicit type.
        if (mediaType.isEmpty()) {
            mediaType = "text/plain";
        }

        String extension = switch (mediaType) {
            case "image/svg+xml" -> "svg";
            case "image/png" -> "png";
            case "image/jpeg" -> "jpg";
            case "image/gif" -> "gif";
            case "image/webp" -> "webp";
            case "image/avif" -> "avif";
            case "image/bmp" -> "bmp";
            case "image/x-icon", "image/vnd.microsoft.icon" -> "ico";
            default -> "bin";
        };

        return new DataUrlType(mediaType, extension);
    }

    public static void save(String dataUrl, Path destination) throws IOException {
        save(dataUrl, destination, false);
    }

    public static void save(
            String dataUrl,
            Path destination,
            boolean requireImage
    ) throws IOException {
        requireDataUrl(dataUrl);

        DataUrlType type = parseType(dataUrl);
        if (requireImage && !type.mediaType().startsWith("image/")) {
            throw new IllegalArgumentException(
                    "Data URL is not an image: " + type.mediaType()
            );
        }

        int comma = dataUrl.indexOf(',');
        String metadata = dataUrl.substring(5, comma);
        String payload = dataUrl.substring(comma + 1);

        boolean base64 = false;
        for (String part : metadata.split(";")) {
            if (part.equalsIgnoreCase("base64")) {
                base64 = true;
                break;
            }
        }

        byte[] bytes = base64
                ? Base64.getDecoder().decode(payload)
                : percentDecode(payload);

        Path parent = destination.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(destination, bytes);
    }

    private static void requireDataUrl(String dataUrl) {
        if (dataUrl == null
                || !dataUrl.regionMatches(true, 0, "data:", 0, 5)) {
            throw new IllegalArgumentException("Not a data URL");
        }
    }

    private static byte[] percentDecode(String value) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);

            if (ch == '%') {
                if (i + 2 >= value.length()) {
                    throw new IllegalArgumentException(
                            "Malformed percent escape in data URL"
                    );
                }

                int high = Character.digit(value.charAt(i + 1), 16);
                int low = Character.digit(value.charAt(i + 2), 16);
                if (high < 0 || low < 0) {
                    throw new IllegalArgumentException(
                            "Malformed percent escape in data URL"
                    );
                }

                out.write((high << 4) | low);
                i += 2;
            } else {
                // Non-ASCII payload characters should be percent-encoded.
                if (ch > 0x7F) {
                    throw new IllegalArgumentException(
                            "Non-ASCII character in data URL payload"
                    );
                }
                out.write(ch);
            }
        }

        return out.toByteArray();
    }
}
