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

package com.urbanelf.iat.ic;

import com.urbanelf.iat.util.JSONSerializable;

public abstract class IC implements JSONSerializable {
    private final String rootUrl;

    public static String PHP_data(String urlString, String data) {
        return urlString + (urlString.endsWith("/") ? "" : "/") + (data.startsWith("?") ? "" : "?") + data;
    }

    public static IC instantiateByVersion(int version, String rootUrl) throws ICUnsupportedException {
        if (version == 4)
            return new IC4(rootUrl);
        else if (version == 5) {
            return new IC5(rootUrl);
        }
        throw new ICUnsupportedException("IC version " + version + " has no class candidate");
    }

    public IC(String rootUrl) {
        this.rootUrl = rootUrl;
    }

    public abstract int getVersionNumber();

    public String getRootUrl() {
        return rootUrl;
    }
}
