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

package com.urbanelf.iat.ui.component;

import java.awt.FontMetrics;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.JLabel;

public class EllipsisLabel extends JLabel {
    private String fullText = "";

    public EllipsisLabel(String text) {
        setFullText(text);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                refreshText();
            }
        });
    }

    public void setFullText(String text) {
        fullText = text == null ? "" : text;
        setToolTipText(fullText.isEmpty() ? null : fullText);
        refreshText();
    }

    private void refreshText() {
        FontMetrics fm = getFontMetrics(getFont());
        int available = getWidth() - getInsets().left - getInsets().right;

        if (available <= 0 || fm.stringWidth(fullText) <= available) {
            super.setText(fullText);
            return;
        }

        String ellipsis = "…";
        int end = fullText.length();

        while (end > 0 && fm.stringWidth(fullText.substring(0, end) + ellipsis) > available) {
            end--;
        }

        super.setText(end > 0 ? fullText.substring(0, end) + ellipsis : "");
    }
}
