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

import com.urbanelf.iat.Core;
import com.urbanelf.iat.content.writer.WriterTracker;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class FlatResourceUtils {
    private static final String TAG = FlatResourceUtils.class.getSimpleName();

    private FlatResourceUtils() {} // prevent instantiation

    public static String flattenResource(String url, Path resPath, ResourceType resourceType, WriterTracker tracker) {
        return flattenResource(url, resPath, resourceType, tracker, true);
    }

    public static String flattenResource(String url, Path resPath, ResourceType resourceType, WriterTracker tracker, boolean fallbackToUrl) {
        URI uri;
        
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            Core.error(TAG, "Invalid URL: '" + url + "'; falling back to URL", e);
            return url;
        }
    
        String resourceName = URLUtils.getResourceName(url);
        String scheme = uri.getScheme();

        if ("data".equalsIgnoreCase(scheme)) {
            DataUrlSaver.DataUrlType dataUrlType = DataUrlSaver.parseType(url);
            resourceName = HashUtils.hashMD5(Long.toString(System.nanoTime())) + "." + dataUrlType.extension();
        }

        resourceName = resourceName.replaceAll("[<>:\"/\\\\|?*\\x00-\\x1F]", "_");
        
        Path dstPath = resPath.resolve(resourceName);
        String relativeDstPathString = Paths.get("..", resPath.getFileName().toString(), resourceName).toString();
        
        // Do not download resource if it already exists
        if (!Files.exists(dstPath)) {
            try {
                if (!downloadResource(uri, dstPath, resourceType, tracker)) {
                    // method returns false when an issue occurred
                    // if fallbackToUrl is false, leave bad resource path
                    // (useful so user can see something is wrong, particularly because some resources change constantly and must be downloaded)
                    return fallbackToUrl ? url : relativeDstPathString;
                }
            } catch (IOException | InterruptedException | IllegalArgumentException e) {
                Core.error(TAG, "Error flattening resource at '" + url + "' to " + resPath + "; falling back to URL", e);
                return url;
            }
        } else {
            Core.warning(TAG, "Resource already exists: '" + dstPath.getFileName() + "'; skipping");
        }
        // Returns a relative path to the resource (useful inside the HTML templates)
        return relativeDstPathString;
    }

    private static boolean downloadResource(URI uri, Path dstPath, ResourceType resourceType, WriterTracker tracker) throws IOException, InterruptedException, IllegalArgumentException {
        String scheme = uri.getScheme();

        if ("data".equalsIgnoreCase(scheme)) {
            try {
                Core.info(TAG, "Starting data URL save; destination=" + dstPath);
                DataUrlSaver.save(uri.toString(), dstPath,
                        resourceType == ResourceType.Image);
                Core.info(TAG, "Finished data URL save; bytes=" + Files.size(dstPath));
                return true;
            } catch (IOException e) {
                Core.error(TAG, "Error saving data URL to " + dstPath, e);
                return false;
            }
        } else if ("http".equalsIgnoreCase(scheme)
                || "https".equalsIgnoreCase(scheme)) {
            Core.info(TAG, "Starting HTTP download for " + uri);
            return downloadWithHttpClient(uri, dstPath, resourceType, tracker);
        } else {
            throw new IllegalArgumentException("Unsupported URL scheme: " + scheme);
        }
    }
    
    private static boolean downloadWithHttpClient(URI uri, Path dstPath, ResourceType resourceType, WriterTracker tracker) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .timeout(Duration.ofSeconds(30))
                .uri(uri)
                .build();

        HttpResponse<InputStream> response =
                client.send(request, HttpResponse.BodyHandlers.ofInputStream());

        // Collect info
        String contentType = response.headers()
                .firstValue("Content-Type")
                .orElse("");
        int responseCode = response.statusCode();
        long totalBytes = response.headers()
                .firstValueAsLong("Content-Length")
                .orElse(-1);

        // Early exit cases
        if (!contentType.toLowerCase().startsWith(resourceType.contentPrefix)) {
            Core.warning(TAG, "Failed to flatten: '" + uri + "': bad ContentType '" + contentType + "' (response: " + responseCode + "); falling back to URL");
            return false;
        }
        // Do not accept partial content, for example
        if (responseCode != 200) {
            Core.warning(TAG, "Failed to flatten: '" + uri + "' (response: " + responseCode + "); falling back to URL");
            return false;
        }

        // TODO: Add check here for CONFIG option of a megabyte limit per file (if exceed, return false)

        try (InputStream in = response.body();
             OutputStream out = Files.newOutputStream(dstPath)) {

            byte[] buffer = new byte[8192];
            long bytesRead = 0;
            int count;

            while ((count = in.read(buffer)) != -1) {
                out.write(buffer, 0, count);
                bytesRead += count;

                // Update tracker
                tracker.downloadUpdate(bytesRead, totalBytes);
            }
        }

        // Verify content is correct and is complete
        if (Files.size(dstPath) == 0) {
            Core.warning(TAG, "Failed to flatten: '" + uri + "': file empty (response: " + responseCode + "); falling back to URL");
            Files.deleteIfExists(dstPath); // remove empty
            return false;
        }

        Core.info(TAG, "Flattened '" + uri + "' (response: " + responseCode + ")");
        return true;
    }

    public enum ResourceType {
        Image("image/");

        final String contentPrefix;

        ResourceType(String contentPrefix) {
            this.contentPrefix = contentPrefix;
        }
    }
}
