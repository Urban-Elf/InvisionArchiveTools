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

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class FlatResourceUtils {
    private static final String TAG = FlatResourceUtils.class.getSimpleName();

    private FlatResourceUtils() {} // prevent instantiation

    public static String flattenResource(String url, Path resPath, ResourceType resourceType) {
        return flattenResource(url, resPath, resourceType, true);
    }

    public static String flattenResource(String url, Path resPath, ResourceType resourceType, boolean fallbackToUrl) {
        String resourceName = URLUtils.getResourceName(url);
        Path dstPath = resPath.resolve(resourceName);
        // Do not download resource if it already exists
        if (!Files.exists(dstPath)) {
            HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .build();
            try {
                HttpResponse<Path> response =
                        client.send(request, HttpResponse.BodyHandlers.ofFile(dstPath));

                int responseCode = response.statusCode();
                String contentType = response.headers()
                        .firstValue("Content-Type")
                        .orElse("");

                // Verify content is correct and is complete
                if (fallbackToUrl && responseCode != 200
                        || !contentType.toLowerCase().startsWith(resourceType.contentPrefix)
                        || Files.size(dstPath) == 0) {
                    Core.warning(TAG, "Failed to flatten: '" + url + "' (response: " + responseCode + "); falling back to URL");
                    Files.deleteIfExists(dstPath); // remove empty, error, or non-image output
                    return url;
                }
                Core.info(TAG, "Flattened '" + url + "' (response: " + responseCode + ")");
            } catch (IOException | InterruptedException e) {
                Core.error(TAG, "Error flattening resource at '" + url + "' to " + resPath + "; falling back to URL", e);
                return url;
            }
        } else {
            Core.warning(TAG, "Resource already exists: '" + dstPath.getFileName() + "'; skipping");
        }
        // Returns a relative path to the resource (useful inside the HTML templates)
        return Paths.get("..", resPath.getFileName().toString(), resourceName).toString();
    }

    public enum ResourceType {
        Image("image/");

        final String contentPrefix;

        ResourceType(String contentPrefix) {
            this.contentPrefix = contentPrefix;
        }
    }
}
