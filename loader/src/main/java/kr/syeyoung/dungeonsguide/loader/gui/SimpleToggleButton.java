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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class SimpleToggleButton extends JComponent {
    private static final Color BACKGROUND = new Color(0x151515);
    private static final Color KNOB_BORDER = new Color(0x333333);
    private static final Color KNOB_BORDER_HOVERED = new Color(0x555555);
    private static final Color ENABLED = new Color(0x00FF00);
    private static final Color DISABLED = new Color(0xFF0000);

    private boolean enabled;
    private boolean hovered;

    public SimpleToggleButton(boolean enabled) {
        this.enabled = enabled;
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                SimpleToggleButton.this.enabled = !SimpleToggleButton.this.enabled;
                repaint();
            }
        });
    }

    public boolean isToggled() {
        return enabled;
    }

    public void setToggled(boolean enabled) {
        this.enabled = enabled;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        return new Dimension(48, 22);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth(), height = getHeight();
        g2.setColor(BACKGROUND);
        g2.fillRoundRect(0, 0, width, height, height, height);

        int knobX = enabled ? width - height : 0;
        g2.setColor(hovered ? KNOB_BORDER_HOVERED : KNOB_BORDER);
        g2.fillRoundRect(knobX, 0, height, height, height, height);
        g2.setColor(enabled ? ENABLED : DISABLED);
        g2.fillRoundRect(knobX + 2, 2, height - 4, height - 4, height - 4, height - 4);
    }
}
