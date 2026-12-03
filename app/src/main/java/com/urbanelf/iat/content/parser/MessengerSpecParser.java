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

package com.urbanelf.iat.content.parser;

import com.urbanelf.iat.content.model.Meta;
import com.urbanelf.iat.content.model.RefreshSpec;
import com.urbanelf.iat.content.model.messenger.MessengerMeta;
import com.urbanelf.iat.content.model.messenger.MessengerRefreshSpec;
import com.urbanelf.iat.ic.ICUnsupportedException;

import org.json.JSONException;

import java.io.IOException;
import java.nio.file.Path;

public class MessengerSpecParser extends SpecParser {
    @Override
    public Meta parseMetadata(Path path) throws IOException, JSONException {
        return new MessengerMeta(parseJsonFile(path));
    }

    @Override
    public RefreshSpec parseRefreshSpec(Path path) throws IOException, JSONException, ICUnsupportedException {
        return new MessengerRefreshSpec(parseJsonFile(path));
    }
}
