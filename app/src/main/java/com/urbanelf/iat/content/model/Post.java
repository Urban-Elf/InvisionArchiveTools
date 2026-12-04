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

import com.urbanelf.iat.Core;
import com.urbanelf.iat.content.writer.WriterTracker;
import com.urbanelf.iat.util.FlatResource;
import com.urbanelf.iat.util.FlatResourceUtils;
import com.urbanelf.iat.util.URLUtils;

import org.json.JSONObject;

import java.nio.file.Path;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

public class Post implements FlatResource {
    private final String author;
    private final String dateTime;
    private final String link;
    private String content;

    public Post(JSONObject jsonObject) {
        this.author = jsonObject.getString("author");
        this.dateTime = jsonObject.getString("datetime");
        this.link = jsonObject.getString("link");
        this.content = jsonObject.getString("content");
    }

    @Override
    public void flatten(Path resPath, WriterTracker tracker) {
        Document document = Jsoup.parse(content);

        for (Element link : document.select("a:has(img)")) {
            String newPath = null;
            
            for (Element image : link.select("img[src]")) {
                String src = image.attr("src");
                // Update hint
                tracker.hintUpdate("Download image '" + URLUtils.normalizeURLString(src) + "'");
                // Works fine here to assign every time since there should only be one image in an <a> element
                newPath = FlatResourceUtils.flattenResource(src, resPath, FlatResourceUtils.ResourceType.Image, tracker);
                image.attr("src", newPath);
            }

            if (newPath != null) {
                link.attr("href", newPath);
            }
        }
        
        // Update post content
        content = document.html();
    }

    public String getAuthor() {
        return author;
    }

    public String getDateTime() {
        return dateTime;
    }

    public String getLink() {
        return link;
    }

    public String getContent() {
        return content;
    }
}
