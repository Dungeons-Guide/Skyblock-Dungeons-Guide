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

import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Path;
import java.nio.file.Paths;

public class LocalSource implements IDGSource {
    public static final String CLASS = "/kr/syeyoung/dungeonsguide/mod/DungeonsGuide.class";

    private final Path root;

    public LocalSource() throws DungeonsGuideLoadingException {
        URL url = LocalSource.class.getResource(CLASS);
        if (url == null) throw new DungeonsGuideLoadingException(CLASS + " is not on the classpath");
        try {
            URLConnection connection = url.openConnection();
            if (connection instanceof JarURLConnection jarConnection) {
                root = Paths.get(jarConnection.getJarFileURL().toURI());
                return;
            }
            root = Paths.get(url.toURI()).getParent().getParent().getParent().getParent().getParent();
        } catch (IOException | URISyntaxException e) {
            throw new DungeonsGuideLoadingException("local:unknown", e);
        }
    }

    @Override
    public Path obtainJar() {
        return root;
    }

    @Override
    public String sourceName() {
        return "local";
    }

    @Override
    public String version() {
        return "unknown";
    }

    @Override
    public String branch() {
        return null;
    }
}
