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

package kr.syeyoung.dungeonsguide.loader.branch;

import com.electronwill.nightconfig.core.file.FileConfig;
import com.electronwill.nightconfig.toml.TomlFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class BranchState {
    private final FileConfig state;

    private BranchState(FileConfig state) {
        this.state = state;
    }

    public static BranchState load(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        FileConfig state = FileConfig.builder(file, TomlFormat.instance()).sync().preserveInsertionOrder().build();
        state.load();
        return new BranchState(state);
    }

    public String getPayload(String branch) {
        return state.get(List.of(branch, "payload"));
    }

    public void setPayload(String branch, String payload) {
        state.set(List.of(branch, "payload"), payload);
    }

    public int getMandatory(String branch) {
        return state.getIntOrElse(List.of(branch, "mandatory"), 0);
    }

    public void setMandatory(String branch, int mandatory) {
        state.set(List.of(branch, "mandatory"), mandatory);
    }

    public void save() {
        state.save();
    }
}
