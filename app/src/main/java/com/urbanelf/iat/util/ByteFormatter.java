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

import java.util.Locale;

public final class ByteFormatter {
    private static final String[] UNITS = {"kB", "MB", "GB", "TB"};

    private ByteFormatter() {}

    public static String format(long bytes) {
        if (bytes < 0) {
            throw new IllegalArgumentException("bytes must be non-negative");
        }

        double value = bytes / 1_000.0;
        int unitIndex = 0;

        while (value >= 1_000 && unitIndex < UNITS.length - 1) {
            value /= 1_000;
            unitIndex++;
        }

        return String.format(Locale.ROOT, "%.2f %s", value, UNITS[unitIndex]);
    }
}
