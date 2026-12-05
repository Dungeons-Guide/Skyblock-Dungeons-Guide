/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2022  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.loader.util;

import kr.syeyoung.dungeonsguide.loader.gui.ProgressWindow;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Stack;

public class ProgressStateHolder {
    private static final Logger logger = LogManager.getLogger("DungeonsGuideLoader");

    private static final Stack<ProgressWindow.Bar> progressBarStack = new Stack<>();
    private static ProgressWindow window;

    public static void pushProgress(String name, int steps) {
        progressBarStack.push(new ProgressWindow.Bar(name, "", 0, steps));
        if (window == null) {
            try {
                window = new ProgressWindow();
            } catch (IOException e) {
                logger.warn("Failed to show the progress window", e);
            }
        }
        show();
    }

    public static void step(String title) {
        ProgressWindow.Bar progressBar = progressBarStack.pop();
        progressBarStack.push(new ProgressWindow.Bar(progressBar.name(), title, progressBar.step() + 1, progressBar.steps()));
        show();
    }

    public static void pop() {
        progressBarStack.pop();
        if (!progressBarStack.isEmpty()) {
            show();
            return;
        }
        if (window == null) return;
        window.close();
        window = null;
    }

    private static void show() {
        if (window == null) return;
        try {
            window.show(new ArrayList<>(progressBarStack));
        } catch (IOException e) {
            logger.warn("Failed to update the progress window", e);
        }
    }
}
