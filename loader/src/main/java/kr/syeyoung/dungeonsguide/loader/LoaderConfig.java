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

package kr.syeyoung.dungeonsguide.loader;

import kr.syeyoung.dungeonsguide.loader.api.LoaderSettings;
import lombok.Getter;
import com.electronwill.nightconfig.core.file.FileConfig;
import com.electronwill.nightconfig.toml.TomlFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class LoaderConfig implements LoaderSettings {
    @Getter
    private static LoaderConfig instance;

    private final FileConfig config;

    private LoaderConfig(FileConfig config) {
        this.config = config;
    }

    public static LoaderConfig load(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        FileConfig config = FileConfig.builder(file, TomlFormat.instance()).sync().preserveInsertionOrder().build();
        config.load();
        config.add("modsource", "auto");
        config.add("remoteBranch", "$default");
        config.add("remoteVersion", "latest");
        config.add("splash", false);
        config.add("diagnostics", true);
        instance = new LoaderConfig(config);
        return instance;
    }

    public String getModsource() {
        return config.get("modsource");
    }

    public void setModsource(String modsource) {
        config.set("modsource", modsource);
    }

    public String getRemoteBranch() {
        return config.get("remoteBranch");
    }

    public void setRemoteBranch(String remoteBranch) {
        config.set("remoteBranch", remoteBranch);
    }

    public String getRemoteVersion() {
        return config.get("remoteVersion");
    }

    public void setRemoteVersion(String remoteVersion) {
        config.set("remoteVersion", remoteVersion);
    }

    @Override
    public boolean isSplash() {
        return config.get("splash") instanceof Boolean splash && splash;
    }

    @Override
    public void setSplash(boolean splash) {
        config.set("splash", splash);
    }

    @Override
    public boolean isDiagnostics() {
        return config.get("diagnostics") instanceof Boolean diagnostics && diagnostics;
    }

    @Override
    public void setDiagnostics(boolean diagnostics) {
        config.set("diagnostics", diagnostics);
    }

    @Override
    public void save() {
        config.save();
    }
}
