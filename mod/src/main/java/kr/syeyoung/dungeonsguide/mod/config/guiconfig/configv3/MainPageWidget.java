/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2023  cyoung06 (syeyoung)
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

package kr.syeyoung.dungeonsguide.mod.config.guiconfig.configv3;

import net.minecraft.util.Util;
import kr.syeyoung.dungeonsguide.mod.online.update.LoaderInfo;
import kr.syeyoung.dungeonsguide.mod.config.guiconfig.location2.HUDLocationConfig;
import kr.syeyoung.dungeonsguide.mod.config.onboarding.OnboardingWelcomePage;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.dungeon.map.MapConfiguration;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.GlobalHUDScale;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Scaler;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.Modal;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.ModalConfirm;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.PopupMgr;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.gui.xml.data.WidgetList;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public class MainPageWidget extends AnnotatedImportOnlyWidget {
    private static final Logger logger = LogManager.getLogger("MainPageWidget");

    @Bind(variableName = "categories")
    public final BindableAttribute categories = new BindableAttribute<>(WidgetList.class);
    @Bind(variableName = "changeVersion")
    public final BindableAttribute<String> changeVersion = new BindableAttribute<>(String.class);

    public MainPageWidget() {
        super(Identifier.parse("dungeonsguide:gui/config/mainpage.gui"));
        categories.setValue(buildCategory());
        changeVersion.setValue(LoaderInfo.current() != null ? "show" : "hide");
    }


    private List<Widget> buildCategory() {
        return FeatureRegistry.getFeaturesByCategory().keySet().stream().map(a -> a.split("\\.")[0])
                .collect(Collectors.toSet()).stream()
                .map( a -> new CategoryItem(() -> new CategoryPageWidget(a), a,
                        FeatureRegistry.getCategoryDescription().getOrDefault(a, "idk")).triggerSidemenu())
                .collect(Collectors.toList());
    }

    @On(functionName = "guiconfig")
    public void guiConfig() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Minecraft.getInstance().gui.setScreen(new GuiScreenAdapter(new GlobalHUDScale(new HUDLocationConfig(null)), Minecraft.getInstance().gui.screen()));
    }
    @On(functionName = "discord")
    public void discord() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Util.getPlatform().openUri("https://dungeons.guide/discord");
    }

    @On(functionName = "github")
    public void github() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Util.getPlatform().openUri("https://github.com/Dungeons-Guide/Skyblock-Dungeons-Guide/");
    }
    @On(functionName = "store")
    public void store() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Util.getPlatform().openUri("https://store.dungeons.guide/");
    }
    @On(functionName = "modrinth")
    public void modrinth() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Util.getPlatform().openUri("https://modrinth.com/mod/dungeons-guide");
    }
    @On(functionName = "docs")
    public void docs() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Util.getPlatform().openUri("https://docs.dungeons.guide/");
    }

    @On(functionName = "changeversion")
    public void changeVersion() {
        ModalConfirm modalMessage = new ModalConfirm("Minecraft will restart and open the Dungeons Guide version chooser.");
        PopupMgr.getPopupMgr(getDomElement()).openPopup(new Modal(300, 200, "Change Version", modalMessage, true), (a) -> {
            if (a != Boolean.TRUE) return;
            List<String> command = new ArrayList<>();
            command.add(ProcessHandle.current().info().command().orElseThrow());
            command.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments().stream().filter(arg -> !arg.startsWith("-Ddg.choose=")).toList());
            command.add("-Ddg.choose=true");
            command.add("-cp");
            command.add(System.getProperty("java.class.path"));
            command.add(System.getProperty("sun.java.command").split(" ")[0]);
            command.addAll(Arrays.asList(FabricLoader.getInstance().getLaunchArguments(false)));
            try {
                new ProcessBuilder(command).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            } catch (IOException e) {
                logger.error("Failed to relaunch Minecraft", e);
                return;
            }
            Minecraft.getInstance().stop();
        });
    }

    @On(functionName = "setupwizard")
    public void setupwizard() {
        ModalConfirm modalMessage = new ModalConfirm("Triggering Setup Wizard can reset some of your configuration.");
        PopupMgr.getPopupMgr(getDomElement()).openPopup(new Modal(300, 200, "Are you sure?", modalMessage, true), (a) -> {
            if (a == null) return;
            if (a == Boolean.TRUE) {
                OnboardingWelcomePage onboarding = new OnboardingWelcomePage();
                Scaler scaler = new Scaler();
                scaler.child.setValue(onboarding);
                onboarding.scale.exportTo(scaler.scale);
                Minecraft.getInstance().gui.setScreen(new GuiScreenAdapter(scaler, GuiScreenAdapter.getAdapter(getDomElement()), true));
            }
        });
    }
}
