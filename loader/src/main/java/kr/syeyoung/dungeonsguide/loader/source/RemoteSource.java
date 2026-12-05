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
import kr.syeyoung.dungeonsguide.loader.branch.Update;
import kr.syeyoung.dungeonsguide.loader.branch.UpdateRetrieverUtil;
import kr.syeyoung.dungeonsguide.loader.exceptions.DungeonsGuideLoadingException;
import kr.syeyoung.dungeonsguide.loader.exceptions.NoVersionFoundException;
import kr.syeyoung.dungeonsguide.loader.util.ProgressStateHolder;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class RemoteSource implements IDGSource {
    private final String friendlyBranchName;
    private final long branchId;
    private final long updateId;
    private String friendlyVersionName = "";
    private final Path jar;

    public RemoteSource(String friendlyBranchName, long branchId, long updateId, Path extractDir) throws DungeonsGuideLoadingException {
        this.friendlyBranchName = friendlyBranchName;
        this.branchId = branchId;
        this.updateId = updateId;
        this.jar = extractDir.resolve("remote").resolve(branchId + "-" + updateId + ".jar");

        ProgressStateHolder.pushProgress("Loading - Remote Loader", 3);
        try {
            Update target;
            try {
                target = UpdateRetrieverUtil.getUpdate(branchId, updateId);
                ProgressStateHolder.step("Getting Update Meta");
                friendlyVersionName = target.getName();
                if (target.getMetadata().has("loaderVersion") && target.getMetadata().getInt("loaderVersion") > LoaderMeta.LOADER_VERSION) {
                    throw new DungeonsGuideLoadingException("This version of Dungeons Guide requires loader version: " + target.getMetadata().getInt("loaderVersion") +" But current loader version: "+ LoaderMeta.LOADER_VERSION);
                }
            } catch (Exception e) {
                throw new NoVersionFoundException(friendlyBranchName, friendlyVersionName, branchId+"@"+updateId, e);
            }

            byte[] mod;
            ProgressStateHolder.step("Downloading Mod");
            try (InputStream in = UpdateRetrieverUtil.downloadFile(target, "mod.jar")) {
                mod = in.readAllBytes();
            }
            byte[] signature;
            ProgressStateHolder.step("Downloading Signature");
            try (InputStream in = UpdateRetrieverUtil.downloadFile(target, "mod.jar.asc")) {
                signature = in.readAllBytes();
            }
            SignatureValidator.validateVersion1Signature(target, mod, signature);

            Files.createDirectories(jar.getParent());
            Files.write(jar, mod);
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
        return friendlyBranchName+"("+branchId+")@"+friendlyVersionName+"("+updateId+")";
    }
}
