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

package com.urbanelf.iat.content.model;

import com.urbanelf.iat.content.writer.WriterTracker;
import com.urbanelf.iat.util.FlatResource;
import com.urbanelf.iat.util.FlatResourceUtils;

import org.json.JSONObject;

import java.nio.file.Path;
import java.util.ArrayList;

public class Reaction implements FlatResource {
    private String image;
    private final String name;
    private final int count;
    private final ArrayList<Reactor> reactors;

    public Reaction(JSONObject jsonObject) {
        image = jsonObject.getString("image");
        name = jsonObject.getString("name");
        count = jsonObject.getInt("count");
        reactors = new ArrayList<>();
        jsonObject.getJSONArray("reactors")
                .forEach(jsonReactor -> reactors.add(new Reactor((JSONObject) jsonReactor)));
    }

    @Override
    public void flatten(Path resPath, WriterTracker tracker) {
        image = FlatResourceUtils.flattenResource(image, resPath, FlatResourceUtils.ResourceType.Image, tracker);
        reactors.forEach(reactor -> reactor.flatten(resPath, tracker));
    }

    public String getImage() {
        return image;
    }

    public String getName() {
        return name;
    }

    public int getCount() {
        return count;
    }

    public ArrayList<Reactor> getReactors() {
        return reactors;
    }
}
