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

import kr.syeyoung.dungeonsguide.loader.exceptions.DungeonsGuideLoadingException;
import kr.syeyoung.dungeonsguide.loader.source.IDGSource;
import kr.syeyoung.dungeonsguide.loader.source.RemoteSource;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.impl.FormattedException;
import net.fabricmc.loader.impl.util.Localization;
import net.fabricmc.loader.impl.util.StringUtil;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import net.fabricmc.loader.impl.ModContainerImpl;
import net.fabricmc.loader.impl.discovery.ModCandidateImpl;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import net.fabricmc.loader.impl.lib.classtweaker.api.ClassTweakerReader;
import net.fabricmc.loader.impl.lib.classtweaker.reader.ClassTweakerFormatException;
import net.fabricmc.loader.impl.metadata.DependencyOverrides;
import net.fabricmc.loader.impl.metadata.EntrypointMetadata;
import net.fabricmc.loader.impl.metadata.LoaderModMetadata;
import net.fabricmc.loader.impl.metadata.ModMetadataParser;
import net.fabricmc.loader.impl.metadata.NestedJarEntry;
import net.fabricmc.loader.impl.metadata.ParseMetadataException;
import net.fabricmc.loader.impl.metadata.VersionOverrides;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;
import org.spongepowered.asm.mixin.FabricUtil;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.transformer.Config;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ChainLoader {
    private static final Logger logger = LogManager.getLogger("DungeonsGuideLoader");

    private final Path extractDir;
    private IDGSource source;
    private LoaderModMetadata metadata;

    public ChainLoader(Path extractDir) {
        this.extractDir = extractDir;
    }

    @SuppressWarnings("unchecked")
    public void load(IDGSource source) throws DungeonsGuideLoadingException {
        this.source = source;
        logger.info("Loading Dungeons Guide from {}:{}", source.sourceName(), source.version());
        Path jar = source.obtainJar();

        try (FileSystem fs = Files.isDirectory(jar) ? null : FileSystems.newFileSystem(jar)) {
            Path root = fs == null ? jar : fs.getPath("/");
            JSONObject modJson = new JSONObject(Files.readString(root.resolve("fabric.mod.json")));
            JSONObject custom = modJson.optJSONObject("custom") == null ? new JSONObject() : modJson.getJSONObject("custom");
            custom.put("dungeonsguide:loader", new JSONObject()
                    .put("source", source.sourceName())
                    .putOpt("branch", source.branch())
                    .put("version", source instanceof RemoteSource remote ? remote.getUpdate().name() : source.version()));
            modJson.put("custom", custom);
            try (InputStream in = new ByteArrayInputStream(modJson.toString().getBytes(StandardCharsets.UTF_8))) {
                metadata = ModMetadataParser.parseMetadata(in, jar.toString(), Collections.emptyList(), new VersionOverrides(), new DependencyOverrides(FabricLoader.getInstance().getConfigDir()), FabricLoader.getInstance().isDevelopmentEnvironment());
            }

            StringBuilder errors = new StringBuilder();
            Method formatVersionRequirements = Class.forName("net.fabricmc.loader.impl.discovery.ResultAnalyzer").getDeclaredMethod("formatVersionRequirements", Collection.class);
            formatVersionRequirements.setAccessible(true);
            String mod = String.format("%s '%s' (%s)", Localization.format("resolution.type.mod"), metadata.getName(), metadata.getId());
            for (ModDependency dependency : metadata.getDependencies()) {
                if (dependency.getKind() != ModDependency.Kind.DEPENDS) continue;
                Optional<ModContainer> installed = FabricLoader.getInstance().getModContainer(dependency.getModId());
                if (installed.isPresent() && dependency.matches(installed.get().getMetadata().getVersion())) continue;
                String requirement = (String) formatVersionRequirements.invoke(null, dependency.getVersionIntervals());
                errors.append("\n - ").append(StringUtil.capitalize(installed.isPresent()
                        ? Localization.format("resolution.depends.mismatch", mod, metadata.getVersion().getFriendlyString(),
                                String.format("%s '%s' (%s)", Localization.format("resolution.type.mod"), installed.get().getMetadata().getName(), dependency.getModId()),
                                requirement, installed.get().getMetadata().getVersion().getFriendlyString(), 1)
                        : Localization.format("resolution.depends.missing", mod, metadata.getVersion().getFriendlyString(), dependency.getModId(), requirement)));
            }
            if (!errors.isEmpty()) throw FormattedException.ofLocalized("exception.incompatible", errors.toString());

            Files.createDirectories(extractDir.resolve("jars"));
            for (NestedJarEntry nested : metadata.getJars()) {
                Path nestedJar = root.resolve(nested.getFile());
                Path extracted = extractDir.resolve("jars").resolve(nestedJar.getFileName().toString());
                Files.copy(nestedJar, extracted, StandardCopyOption.REPLACE_EXISTING);

                String id = null;
                try (FileSystem nestedFs = FileSystems.newFileSystem(extracted)) {
                    Path nestedModJson = nestedFs.getPath("fabric.mod.json");
                    if (Files.exists(nestedModJson)) {
                        try (InputStream in = Files.newInputStream(nestedModJson)) {
                            id = ModMetadataParser.parseMetadata(in, extracted.toString(), Collections.emptyList(), new VersionOverrides(), new DependencyOverrides(FabricLoader.getInstance().getConfigDir()), FabricLoader.getInstance().isDevelopmentEnvironment()).getId();
                        }
                    }
                }
                // TODO: an older copy already loaded by another mod wins; needs the restart prompt
                if (id != null && FabricLoader.getInstance().isModLoaded(id)) {
                    logger.warn("{} is already loaded, using the loaded copy", id);
                    continue;
                }
                FabricLauncherBase.getLauncher().addToClassPath(extracted);
            }

            String classTweaker = metadata.getClassTweaker();
            if (classTweaker != null) {
                try (BufferedReader reader = Files.newBufferedReader(root.resolve(classTweaker))) {
                    ClassTweakerReader.create(FabricLoaderImpl.INSTANCE.getClassTweaker()).read(reader, FabricLauncherBase.getLauncher().getMappingConfiguration().getRuntimeNamespace());
                }
            }
        } catch (IOException | ParseMetadataException | ClassTweakerFormatException | JSONException | ReflectiveOperationException e) {
            throw new DungeonsGuideLoadingException(source.sourceName() + ":" + source.version(), e);
        }

        FabricLauncherBase.getLauncher().addToClassPath(jar);

        Collection<String> mixinConfigs = metadata.getMixinConfigs(EnvType.CLIENT);
        for (String mixinConfig : mixinConfigs)
            Mixins.addConfiguration(mixinConfig);
        for (Config config : Mixins.getConfigs()) {
            if (!mixinConfigs.contains(config.getName())) continue;
            IMixinConfig mixinConfig = config.getConfig();
            mixinConfig.decorate(FabricUtil.KEY_MOD_ID, metadata.getId());
            mixinConfig.decorate(FabricUtil.KEY_COMPATIBILITY, FabricUtil.COMPATIBILITY_LATEST);
        }

        try {
            Method createPlain = ModCandidateImpl.class.getDeclaredMethod("createPlain", List.class, LoaderModMetadata.class, boolean.class, Collection.class);
            createPlain.setAccessible(true);
            ModCandidateImpl candidate = (ModCandidateImpl) createPlain.invoke(null, Collections.singletonList(jar), metadata, false, Collections.emptyList());
            ModContainerImpl container = new ModContainerImpl(candidate);

            Field mods = FabricLoaderImpl.class.getDeclaredField("mods");
            mods.setAccessible(true);
            ((List<ModContainerImpl>) mods.get(FabricLoaderImpl.INSTANCE)).add(container);

            Field modMap = FabricLoaderImpl.class.getDeclaredField("modMap");
            modMap.setAccessible(true);
            ((Map<String, ModContainerImpl>) modMap.get(FabricLoaderImpl.INSTANCE)).put(metadata.getId(), container);
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.warn("Failed to register Dungeons Guide as a mod, it won't show up as a loaded mod", e);
        }
    }

    public void initialize() throws DungeonsGuideLoadingException {
        for (EntrypointMetadata entrypoint : metadata.getEntrypoints("client")) {
            try {
                Class<?> clazz = Class.forName(entrypoint.getValue(), true, FabricLauncherBase.getLauncher().getTargetClassLoader());
                ((ClientModInitializer) clazz.getDeclaredConstructor().newInstance()).onInitializeClient();
            } catch (Throwable e) {
                throw new DungeonsGuideLoadingException("Exception occurred while calling init\nInfo: " + source.sourceName() + ":" + source.version(), e);
            }
        }
    }
}
