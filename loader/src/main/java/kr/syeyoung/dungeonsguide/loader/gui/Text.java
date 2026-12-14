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

import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Text extends JComponent {
    private static final Pattern TOKEN = Pattern.compile("\\s+|\\S+");

    private final int alignment;
    private final int maxWidth;
    private String text;

    // alignment is SwingConstants.LEFT / CENTER / RIGHT
    public Text(String text, int alignment, int maxWidth) {
        this.text = text;
        this.alignment = alignment;
        this.maxWidth = maxWidth;
        setFocusable(false);
    }

    @Override
    public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                @Override
                public AccessibleRole getAccessibleRole() {
                    return AccessibleRole.LABEL;
                }

                @Override
                public String getAccessibleName() {
                    return text;
                }
            };
        }
        return accessibleContext;
    }

    public void setText(String text) {
        this.text = text;
        revalidate();
        repaint();
    }

    private List<String> wrap(FontMetrics metrics, int width) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            boolean continuation = false;
            Matcher tokens = TOKEN.matcher(paragraph);
            while (tokens.find()) {
                String token = tokens.group();
                if (continuation && line.isEmpty() && token.isBlank()) continue;
                if (metrics.stringWidth(line + token) <= width) {
                    line.append(token);
                    continue;
                }
                if (token.isBlank()) {
                    lines.add(line.toString());
                    line.setLength(0);
                    continuation = true;
                    continue;
                }
                if (!line.isEmpty()) {
                    lines.add(line.toString());
                    line.setLength(0);
                    continuation = true;
                }
                for (char c : token.toCharArray()) {
                    if (!line.isEmpty() && metrics.stringWidth(line.toString() + c) > width) {
                        lines.add(line.toString());
                        line.setLength(0);
                    }
                    line.append(c);
                }
            }
            lines.add(line.toString());
        }
        return lines;
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        FontMetrics metrics = getFontMetrics(getFont());
        Container parent = getParent();
        int available = getWidth() > 0 ? getWidth() : parent != null && parent.getWidth() > 0 ? parent.getWidth() - parent.getInsets().left - parent.getInsets().right : maxWidth;
        int width = Math.min(available, maxWidth);
        List<String> lines = wrap(metrics, width);
        int longest = lines.stream().mapToInt(metrics::stringWidth).max().orElse(0);
        return new Dimension(Math.min(longest, width), lines.size() * metrics.getHeight());
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        int oldWidth = getWidth();
        super.setBounds(x, y, width, height);
        if (oldWidth == width) return;
        EventQueue.invokeLater(this::revalidate);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont());
        g2.setColor(getForeground());
        FontMetrics metrics = g2.getFontMetrics();
        int y = metrics.getAscent();
        for (String line : wrap(metrics, Math.min(getWidth(), maxWidth))) {
            int lineWidth = metrics.stringWidth(line);
            int x = alignment == SwingConstants.CENTER ? (getWidth() - lineWidth) / 2 : alignment == SwingConstants.RIGHT ? getWidth() - lineWidth : 0;
            g2.drawString(line, x, y);
            y += metrics.getHeight();
        }
    }
}
