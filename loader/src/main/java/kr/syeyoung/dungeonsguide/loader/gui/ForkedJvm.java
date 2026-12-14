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

import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ForkedJvm implements AutoCloseable {
    private static final Logger logger = LogManager.getLogger("DungeonsGuideLoader");

    private final Process process;
    private final ObjectOutputStream out;
    private ObjectInputStream in;

    public ForkedJvm(Class<?> main) throws IOException {
        Set<Path> classPath = new LinkedHashSet<>();
        try {
            classPath.add(Paths.get(ForkedJvm.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }
        classPath.addAll(FabricLoader.getInstance().getModContainer("dungeonsguide_loader")
                .orElseThrow(() -> new IOException("dungeonsguide_loader is not loaded"))
                .getOrigin().getPaths());

        List<String> cmd = new ArrayList<>();
        cmd.add(Paths.get(System.getProperty("java.home")).resolve("bin").resolve("java").toAbsolutePath().toString());
        if (System.getProperty("os.name").startsWith("Mac")) {
            cmd.add("-Xdock:name=Dungeons Guide");
            cmd.add("-Dapple.awt.application.name=Dungeons Guide");
        }
        cmd.add("-cp");
        cmd.add(classPath.stream().map(path -> path.toAbsolutePath().toString()).collect(Collectors.joining(File.pathSeparator)));
        cmd.add(main.getName());

        process = new ProcessBuilder(cmd).start();

        Thread logForwarder = new Thread(() -> {
            Logger windowLogger = LogManager.getLogger(main.getSimpleName());
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null)
                    windowLogger.info(line);
            } catch (IOException e) {
                logger.warn("Window log forwarding stopped", e);
            }
        }, "DungeonsGuideLoader Window Log");
        logForwarder.setDaemon(true);
        logForwarder.start();

        out = new ObjectOutputStream(process.getOutputStream());
        out.flush();
    }

    public void send(Serializable message) throws IOException {
        out.writeObject(message);
        out.flush();
    }

    // the stream header is read here, not in the constructor, so a window that never starts can be timed out
    public synchronized Object read() throws IOException {
        if (in == null) in = new ObjectInputStream(process.getInputStream());
        try {
            return in.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException(e);
        }
    }

    @Override
    public void close() {
        try {
            out.close();
        } catch (IOException e) {
            logger.warn("Failed to close the window's input", e);
        }
        process.destroy();
    }
}
