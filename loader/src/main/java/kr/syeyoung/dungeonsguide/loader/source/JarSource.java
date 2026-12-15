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

import kr.syeyoung.dungeonsguide.loader.branch.BranchPayload;
import kr.syeyoung.dungeonsguide.loader.branch.BranchState;
import kr.syeyoung.dungeonsguide.loader.branch.Update;
import kr.syeyoung.dungeonsguide.loader.branch.UpdateBranch;
import kr.syeyoung.dungeonsguide.loader.branch.UpdateRetrieverUtil;
import kr.syeyoung.dungeonsguide.loader.exceptions.DungeonsGuideLoadingException;
import kr.syeyoung.dungeonsguide.loader.exceptions.InvalidSignatureException;
import kr.syeyoung.dungeonsguide.loader.exceptions.MandatoryVersionException;
import lombok.Getter;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.metadata.DependencyOverrides;
import net.fabricmc.loader.impl.metadata.ModMetadataParser;
import net.fabricmc.loader.impl.metadata.ParseMetadataException;
import net.fabricmc.loader.impl.metadata.VersionOverrides;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class JarSource implements IDGSource {
    public static final String BUNDLED = "/META-INF/dungeonsguide/dungeonsguide.jar";
    public static final String MANIFEST = "/META-INF/dungeonsguide/manifest.json";

    private static final Logger logger = LogManager.getLogger("DungeonsGuideLoader");

    private final Path jar;
    private final String version;
    @Getter
    private final String warning;
    private final String branch;

    public JarSource(Path extractDir, BranchState state) throws DungeonsGuideLoadingException {
        jar = extractDir.resolve("dungeonsguide.jar");
        byte[] mod;
        String manifestText = null;
        try {
            try (InputStream in = JarSource.class.getResourceAsStream(BUNDLED)) {
                if (in == null) throw new DungeonsGuideLoadingException(BUNDLED + " is missing from the loader jar");
                mod = in.readAllBytes();
            }
            Files.createDirectories(extractDir);
            Files.write(jar, mod);
            try (FileSystem fs = FileSystems.newFileSystem(jar);
                 InputStream modJson = Files.newInputStream(fs.getPath("fabric.mod.json"))) {
                version = ModMetadataParser.parseMetadata(modJson, jar.toString(), Collections.emptyList(), new VersionOverrides(), new DependencyOverrides(FabricLoader.getInstance().getConfigDir()), false).getVersion().getFriendlyString();
            }
            try (InputStream in = JarSource.class.getResourceAsStream(MANIFEST)) {
                if (in != null) manifestText = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException | ParseMetadataException e) {
            throw new DungeonsGuideLoadingException("jar:unknown", e);
        }

        if (manifestText == null) {
            warning = "This bundled build is not signed";
            branch = null;
            return;
        }
        JSONObject manifest;
        try {
            manifest = new JSONObject(manifestText);
        } catch (JSONException e) {
            logger.warn("The bundled manifest.json is malformed", e);
            warning = "This bundled build failed verification";
            branch = null;
            return;
        }

        String verificationWarning = null;
        try {
            if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(mod)).equalsIgnoreCase(manifest.getString("sha256")))
                throw new InvalidSignatureException("The bundled build does not match its sha256");
            SignatureValidator.getInstance().validate(mod, Update.Signature.of(manifest.getJSONObject("signature")), SignatureValidator.Usage.RELEASE);
        } catch (RuntimeException | NoSuchAlgorithmException e) {
            logger.warn("The bundled build failed verification", e);
            verificationWarning = "This bundled build failed verification";
        }
        warning = verificationWarning;

        branch = manifest.optString("branch", null);
        if (branch == null) return;
        try {
            List<UpdateBranch> bundledBranch = UpdateRetrieverUtil.getUpdateBranches().stream().filter(a -> a.key().equals(branch)).toList();
            if (bundledBranch.isEmpty()) logger.warn("{} is not publicly visible, using its stored mandatory version", branch);
            BranchPayload.verifyAll(bundledBranch, state);
        } catch (IOException | RuntimeException e) {
            logger.warn("Failed to refresh the mandatory version of {}, using the stored one", branch, e);
        }

        int jarMandatory = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(mod))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.getName().equals("versionMeta.properties")) continue;
                Properties properties = new Properties();
                properties.load(zip);
                jarMandatory = Integer.parseInt(properties.getProperty("MANDATORY_VERSION", "0"));
                break;
            }
        } catch (IOException | NumberFormatException e) {
            throw new DungeonsGuideLoadingException("jar:" + version, e);
        }
        if (jarMandatory < state.getMandatory(branch)) throw new MandatoryVersionException(branch, state.getMandatory(branch), jarMandatory);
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

    @Override
    public String branch() {
        return branch;
    }
}
