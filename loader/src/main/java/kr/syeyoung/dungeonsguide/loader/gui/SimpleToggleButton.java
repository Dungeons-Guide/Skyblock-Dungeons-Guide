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
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

public class SimpleToggleButton extends JToggleButton {
    private static final Color BACKGROUND = new Color(0x151515);
    private static final Color KNOB_BORDER = new Color(0x333333);
    private static final Color KNOB_BORDER_HOVERED = new Color(0x555555);
    private static final Color ENABLED = new Color(0x00FF00);
    private static final Color DISABLED = new Color(0xFF0000);
    private static final Color FOCUS = new Color(0xFFFFFF);

    public SimpleToggleButton(String accessibleName, boolean selected) {
        super("", selected);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        getAccessibleContext().setAccessibleName(accessibleName);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "pressed");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("released ENTER"), "released");
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) return super.getPreferredSize();
        return new Dimension(48, 22);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth(), height = getHeight();
        g2.setColor(BACKGROUND);
        g2.fillRoundRect(0, 0, width, height, height, height);
        if (isFocusOwner()) {
            g2.setColor(FOCUS);
            g2.setStroke(new BasicStroke(2));
            g2.drawRoundRect(1, 1, width - 2, height - 2, height, height);
        }

        int knobX = isSelected() ? width - height : 0;
        g2.setColor(getModel().isRollover() ? KNOB_BORDER_HOVERED : KNOB_BORDER);
        g2.fillRoundRect(knobX, 0, height, height, height, height);
        g2.setColor(isSelected() ? ENABLED : DISABLED);
        g2.fillRoundRect(knobX + 2, 2, height - 4, height - 4, height - 4, height - 4);
        g2.dispose();
    }
}
