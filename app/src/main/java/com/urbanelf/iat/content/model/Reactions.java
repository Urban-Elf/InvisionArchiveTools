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

import com.urbanelf.iat.content.model.topic.RecommendedPost;
import com.urbanelf.iat.content.writer.WriterTracker;
import com.urbanelf.iat.util.FlatResource;

import org.json.JSONObject;

import java.nio.file.Path;
import java.util.ArrayList;

public class Reactions implements FlatResource {
    private final String overview;
    private final ArrayList<Reaction> reactions;

    public Reactions(JSONObject jsonObject) {
        overview = jsonObject.getString("overview");
        reactions = new ArrayList<>();
        jsonObject.getJSONArray("reactions")
                .forEach(jsonReaction -> reactions.add(new Reaction((JSONObject) jsonReaction)));
    }

    @Override
    public void flatten(Path resPath, WriterTracker tracker) {
        reactions.forEach(reaction -> reaction.flatten(resPath, tracker));
    }

    public String getOverview() {
        return overview;
    }

    public ArrayList<Reaction> getReactions() {
        return reactions;
    }
}
