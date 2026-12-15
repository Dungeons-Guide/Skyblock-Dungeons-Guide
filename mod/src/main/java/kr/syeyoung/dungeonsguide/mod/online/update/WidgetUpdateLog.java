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

package kr.syeyoung.dungeonsguide.mod.online.update;

import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WidgetUpdateLog extends AnnotatedImportOnlyWidget {
    private static final Logger logger = LogManager.getLogger("OutdatedVersionWarning");

    @Bind(variableName = "updatelog")
    public final BindableAttribute<String> updateLog = new BindableAttribute<>(String.class);
    @Bind(variableName = "version")
    public final BindableAttribute<String> version = new BindableAttribute<>(String.class);

    @Bind(variableName = "relaunch")
    public final BindableAttribute<String> relaunch = new BindableAttribute<>(String.class);
    @Bind(variableName = "modrinth")
    public final BindableAttribute<String> modrinth = new BindableAttribute<>(String.class);
    @Bind(variableName = "github")
    public final BindableAttribute<String> github = new BindableAttribute<>(String.class);

    private final String modrinthLink;
    private final String githubLink;

    public WidgetUpdateLog(String version, String updateLog, boolean relaunch, String modrinthLink, String githubLink) {
        super(Identifier.parse("dungeonsguide:gui/update.gui"));
        this.version.setValue(version);
        this.updateLog.setValue(updateLog);
        this.relaunch.setValue(relaunch ? "show" : "hide");
        this.modrinth.setValue(modrinthLink != null ? "show" : "hide");
        this.github.setValue(githubLink != null ? "show" : "hide");
        this.modrinthLink = modrinthLink;
        this.githubLink = githubLink;
    }

    @On(functionName = "continue")
    public void continueB() {
        Minecraft.getInstance().gui.setScreen(null);
    }

    @On(functionName = "relaunch")
    public void relaunch() {
        List<String> command = new ArrayList<>();
        command.add(ProcessHandle.current().info().command().orElseThrow());
        command.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments().stream().filter(a -> !a.startsWith("-Ddg.choose=")).toList());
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
    }

    @On(functionName = "modrinth")
    public void openModrinth() {
        Util.getPlatform().openUri(modrinthLink);
    }

    @On(functionName = "github")
    public void openGithub() {
        Util.getPlatform().openUri(githubLink);
    }
}
