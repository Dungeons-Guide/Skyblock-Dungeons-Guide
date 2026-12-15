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

package kr.syeyoung.dungeonsguide.mod.online.privacy;

import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.GlobalHUDScale;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public class WidgetPrivacySettings extends AnnotatedWidget {
    @Bind(variableName = "online")
    public final BindableAttribute<Boolean> online = new BindableAttribute<>(Boolean.class);
    @Bind(variableName = "diagnostics")
    public final BindableAttribute<Boolean> diagnostics = new BindableAttribute<>(Boolean.class);
    @Bind(variableName = "dungeonData")
    public final BindableAttribute<Boolean> dungeonData = new BindableAttribute<>(Boolean.class);

    public WidgetPrivacySettings() {
        super(Identifier.parse("dungeonsguide:gui/privacy/privacy_settings.gui"));
        FeatureRegistry.PRIVACY_ONLINE.<Boolean>getParameter("prompted").setValue(true);
        FeatureRegistry.COLLECT_ERRORS.<Boolean>getParameter("prompted").setValue(true);
        FeatureRegistry.COLLECT_DUNGEON_ROOMS.<Boolean>getParameter("prompted").setValue(true);
        online.setValue(FeatureRegistry.PRIVACY_ONLINE.isEnabled());
        diagnostics.setValue(FeatureRegistry.COLLECT_ERRORS.isEnabled());
        dungeonData.setValue(FeatureRegistry.COLLECT_DUNGEON_ROOMS.isEnabled());
        online.addOnUpdate((old, neu) -> {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            FeatureRegistry.PRIVACY_ONLINE.setEnabled(neu);
        });
        diagnostics.addOnUpdate((old, neu) -> {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            FeatureRegistry.COLLECT_ERRORS.setEnabled(neu);
        });
        dungeonData.addOnUpdate((old, neu) -> {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            FeatureRegistry.COLLECT_DUNGEON_ROOMS.setEnabled(neu);
        });
    }

    @On(functionName = "policy")
    public void policy() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Minecraft.getInstance().gui.setScreen(new GuiScreenAdapter(new GlobalHUDScale(new WidgetPrivacyPolicy()), Minecraft.getInstance().gui.screen()));
    }
}
