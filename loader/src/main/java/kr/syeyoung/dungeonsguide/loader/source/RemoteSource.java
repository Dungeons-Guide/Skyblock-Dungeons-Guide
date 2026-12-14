/*
 * Dungeons Guide - The most intelligent Hypixel Skyblock Dungeons Mod
 * Copyright (C) 2021  cyoung06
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

import kr.syeyoung.dungeonsguide.loader.LoaderMeta;
import kr.syeyoung.dungeonsguide.loader.branch.BranchState;
import kr.syeyoung.dungeonsguide.loader.branch.Update;
import kr.syeyoung.dungeonsguide.loader.branch.UpdateBranch;
import kr.syeyoung.dungeonsguide.loader.branch.UpdateRetrieverUtil;
import kr.syeyoung.dungeonsguide.loader.branch.VersionManifest;
import kr.syeyoung.dungeonsguide.loader.exceptions.AssetNotFoundException;
import kr.syeyoung.dungeonsguide.loader.exceptions.DungeonsGuideLoadingException;
import kr.syeyoung.dungeonsguide.loader.exceptions.InvalidSignatureException;
import kr.syeyoung.dungeonsguide.loader.exceptions.MandatoryVersionException;
import kr.syeyoung.dungeonsguide.loader.exceptions.NoVersionFoundException;
import kr.syeyoung.dungeonsguide.loader.util.ProgressStateHolder;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class RemoteSource implements IDGSource {
    private final UpdateBranch branch;
    private final Update update;
    private final Path jar;

    public RemoteSource(UpdateBranch branch, Update update, Path extractDir, BranchState state) throws DungeonsGuideLoadingException {
        this.branch = branch;
        this.update = update;
        this.jar = extractDir.resolve("remote").resolve((branch.key() + "-" + update.name()).replaceAll("[^A-Za-z0-9._-]", "_") + ".jar");

        ProgressStateHolder.pushProgress("Loading - Remote Loader", 3);
        try {
            VersionManifest manifest = VersionManifest.of(update.manifest());
            ProgressStateHolder.step("Getting Update Meta");
            if (manifest.loaderVersion() > LoaderMeta.LOADER_VERSION)
                throw new DungeonsGuideLoadingException("This version of Dungeons Guide requires loader version: " + manifest.loaderVersion() + " But current loader version: " + LoaderMeta.LOADER_VERSION);
            if (!branch.canDownload()) throw new DungeonsGuideLoadingException("You don't have download access to " + branch.name());
            VersionManifest.Jar jarEntry = manifest.findJar(LoaderMeta.PLATFORM, LoaderMeta.MINECRAFT);
            if (jarEntry == null) throw new NoVersionFoundException(branch.key(), update.name(), "No " + LoaderMeta.PLATFORM + " build for Minecraft " + LoaderMeta.MINECRAFT);
            Update.Asset asset = update.assets().stream().filter(a -> a.name().equals(jarEntry.jar())).findFirst()
                    .orElseThrow(() -> new AssetNotFoundException(branch.key(), update.name(), jarEntry.jar()));
            if (asset.signature() == null) throw new InvalidSignatureException(asset.name() + " is not signed");

            byte[] mod = Files.exists(jar) ? Files.readAllBytes(jar) : null;
            boolean cached = mod != null && HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(mod)).equalsIgnoreCase(asset.sha256());
            ProgressStateHolder.step(cached ? "Using Cached Mod" : "Downloading Mod");
            if (!cached) {
                try (InputStream in = UpdateRetrieverUtil.downloadFile(branch.key(), update.name(), asset.name())) {
                    mod = in.readAllBytes();
                }
            }
            ProgressStateHolder.step("Verifying Signature");
            if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(mod)).equalsIgnoreCase(asset.sha256()))
                throw new InvalidSignatureException(asset.name() + " does not match its sha256");
            SignatureValidator.getInstance().validate(mod, asset.signature(), SignatureValidator.Usage.RELEASE);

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
            }
            if (jarMandatory < state.getMandatory(branch.key())) throw new MandatoryVersionException(branch.key(), state.getMandatory(branch.key()), jarMandatory);

            if (!cached) {
                Files.createDirectories(jar.getParent());
                Files.write(jar, mod);
            }
        } catch (DungeonsGuideLoadingException e) {
            throw e;
        } catch (Throwable e) {
            throw new DungeonsGuideLoadingException(sourceName() + ":" + version(), e);
        } finally {
            ProgressStateHolder.pop();
        }
    }

    @Override
    public Path obtainJar() {
        return jar;
    }

    @Override
    public String sourceName() {
        return "remote";
    }

    @Override
    public String version() {
        return branch.name() + "/" + update.name();
    }
}
