/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2026  cyoung06 (syeyoung)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package kr.syeyoung.dungeonsguide.loader.gui;

import javax.swing.*;
import java.awt.*;

public class ConstrainedBox extends JPanel {
    private final int maxWidth;
    private final int maxHeight;

    public ConstrainedBox(int maxWidth, int maxHeight, Component child) {
        super(null);
        setOpaque(false);
        this.maxWidth = maxWidth;
        this.maxHeight = maxHeight;
        add(child);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = getComponent(0).getPreferredSize();
        return new Dimension(Math.min(size.width, maxWidth), Math.min(size.height, maxHeight));
    }

    @Override
    public void doLayout() {
        int width = Math.min(getWidth(), maxWidth);
        int height = Math.min(getHeight(), maxHeight);
        getComponent(0).setBounds((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
    }
}
