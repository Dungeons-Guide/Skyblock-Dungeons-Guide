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

package kr.syeyoung.dungeonsguide.mod.config.onboarding;

import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.Window;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

public class OnboardingWelcomePage extends OnboardingPage {
    @Bind(variableName = "guiScale")
    public final BindableAttribute<String> guiScale = new BindableAttribute<>(String.class);

    private final int maxScale = Minecraft.getInstance().getWindow().calculateScale(0, Minecraft.getInstance().isEnforceUnicode());

    public OnboardingWelcomePage() {
        super("pages/front.gui", 1.0);

        Window window = Minecraft.getInstance().getWindow();
        int suggested = window.getGuiScale();
        Monitor monitor = window.findBestMonitor();
        if (monitor != null) {
            int[] widthMm = new int[1];
            int[] heightMm = new int[1];
            GLFW.glfwGetMonitorPhysicalSize(monitor.monitor(), widthMm, heightMm);
            if (widthMm[0] > 0) {
                double pixelsPerInch = (double) window.getWidth() / window.getScreenWidth() * monitor.currentMode().getWidth() * 25.4 / widthMm[0];
                // 75.6 GUI pixels per inch: scale 4 on a 14" MacBook Pro at 3600 x 2338
                suggested = (int) Math.round(pixelsPerInch / 75.6);
            }
        }
        scale.setValue((double) Math.clamp(suggested, 1, maxScale));
        guiScale.setValue(String.valueOf(scale.getValue().intValue()));
    }

    public OnboardingWelcomePage(double scale) {
        super("pages/front.gui", scale);
        guiScale.setValue(String.valueOf(this.scale.getValue().intValue()));
    }

    @On(functionName = "scaleDown")
    public void scaleDown() {
        if (scale.getValue() <= 1) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        scale.setValue(scale.getValue() - 1);
        guiScale.setValue(String.valueOf(scale.getValue().intValue()));
        getDomElement().requestRelayout();
    }

    @On(functionName = "scaleUp")
    public void scaleUp() {
        if (scale.getValue() >= maxScale) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        scale.setValue(scale.getValue() + 1);
        guiScale.setValue(String.valueOf(scale.getValue().intValue()));
        getDomElement().requestRelayout();
    }
}
