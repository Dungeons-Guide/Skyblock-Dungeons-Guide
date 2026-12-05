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

package kr.syeyoung.dungeonsguide.loader.source;

import kr.syeyoung.dungeonsguide.loader.exceptions.DungeonsGuideLoadingException;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.metadata.DependencyOverrides;
import net.fabricmc.loader.impl.metadata.ModMetadataParser;
import net.fabricmc.loader.impl.metadata.ParseMetadataException;
import net.fabricmc.loader.impl.metadata.VersionOverrides;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;

public class JarSource implements IDGSource {
    public static final String BUNDLED = "/META-INF/dungeonsguide/dungeonsguide.jar";

    private final Path jar;
    private final String version;

    public JarSource(Path extractDir) throws DungeonsGuideLoadingException {
        jar = extractDir.resolve("dungeonsguide.jar");
        try (InputStream in = JarSource.class.getResourceAsStream(BUNDLED)) {
            if (in == null) throw new DungeonsGuideLoadingException(BUNDLED + " is missing from the loader jar");
            Files.createDirectories(extractDir);
            Files.copy(in, jar, StandardCopyOption.REPLACE_EXISTING);
            try (FileSystem fs = FileSystems.newFileSystem(jar);
                 InputStream modJson = Files.newInputStream(fs.getPath("fabric.mod.json"))) {
                version = ModMetadataParser.parseMetadata(modJson, jar.toString(), Collections.emptyList(), new VersionOverrides(), new DependencyOverrides(FabricLoader.getInstance().getConfigDir()), false).getVersion().getFriendlyString();
            }
        } catch (IOException | ParseMetadataException e) {
            throw new DungeonsGuideLoadingException("jar:unknown", e);
        }
    }

    @Override
    public Path obtainJar() {
        return jar;
    }

    @Override
    public String sourceName() {
        return "jar";
    }

    @Override
    public String version() {
        return version;
    }
}
