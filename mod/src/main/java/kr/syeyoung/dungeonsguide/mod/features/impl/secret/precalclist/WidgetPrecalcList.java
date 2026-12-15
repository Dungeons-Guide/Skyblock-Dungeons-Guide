package kr.syeyoung.dungeonsguide.mod.features.impl.secret.precalclist;

import org.lwjgl.util.tinyfd.TinyFileDialogs;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.PointerBuffer;
import net.minecraft.util.Util;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.pathfinding.precalculation.*;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.tooltip.Notification;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.tooltip.WidgetNotificationAutoClose;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.tooltip.WidgetNotificationProgress;
import kr.syeyoung.dungeonsguide.mod.features.impl.secret.precalclist.preset.WidgetPreset;
import kr.syeyoung.dungeonsguide.mod.features.impl.secret.precalclist.preset.WidgetViewPreset;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.Widget;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Column;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.On;
import kr.syeyoung.dungeonsguide.mod.gui.xml.data.WidgetList;
import kr.syeyoung.dungeonsguide.mod.pathfinding.preset.PathfindPreset;
import kr.syeyoung.dungeonsguide.mod.pathfinding.preset.PathfindPresetRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public class WidgetPrecalcList extends AnnotatedImportOnlyWidget {
    @Bind(variableName = "presetsApi")
    public final BindableAttribute<Column> presetApi = new BindableAttribute<>(Column.class);
    @Bind(variableName = "presets")
    public final BindableAttribute<List<Widget>> widgetList = new BindableAttribute(WidgetList.class);

    @Bind(variableName = "presetVisibility")
    public final BindableAttribute<String> presetVisibility = new BindableAttribute<>(String.class, "false");
    @Bind(variableName = "viewPreset")
    public final BindableAttribute<Widget> viewPreset = new BindableAttribute<>(Widget.class);


    public WidgetPrecalcList() {
        super(Identifier.parse("dungeonsguide:gui/features/precalclist/precalclist.gui"));
        loadPresets();
    }

    private List<WidgetPreset> widgetPresetList = new ArrayList<>();

    private void loadPresets() {
        widgetPresetList.clear();
        for (PathfindPreset loadedPreset : PathfindPresetRegistry.getINSTANCE().getLoadedPresets()) {
            WidgetPreset preset = new WidgetPreset(loadedPreset, this);
            widgetPresetList.add(preset);
        }
        widgetList.setValue(new ArrayList<>(widgetPresetList));
    }

    @On(functionName = "create")
    public void createNew() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));

        PathfindPreset pathfindPreset = new PathfindPreset();
        PathfindPresetRegistry.getINSTANCE().register(pathfindPreset);
        addPreset(pathfindPreset);
    }

    @On(functionName = "import")
    public void importFile() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));

        Thread thread = new Thread(DungeonsGuide.THREAD_GROUP, this::_importFile);
        thread.setDaemon(true);
        thread.start();
    }

    @On(functionName = "docs")
    public void docs() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        Util.getPlatform().openUri("https://docs.dungeons.guide/docs/pathfinding/presets/");
    }


    private void _importFile() {

        UUID uuid = UUID.randomUUID();


        try {
            String chosen;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(1);
                filters.put(stack.UTF8("*.zip")).flip();
                chosen = TinyFileDialogs.tinyfd_openFileDialog("Select Import Target", null, filters, "Dungeons Guide Preset Export", false);
            }
            if (chosen == null) return;

            File target = new File(chosen);


            WidgetNotificationProgress progress = new WidgetNotificationProgress(uuid, "Importing Preset :: "+target.getName());
            FeatureRegistry.NOTIFICATIONS.getRootWidget().updateNotification(uuid, progress);

            WidgetNotificationProgress.Progress openingFile = new WidgetNotificationProgress.Progress("Opening File...", null, null, false);
            progress.addProgress(openingFile);
            PathfindPreset preset;
            try (ZipFile zipFile = new ZipFile(target)) {

                if (!"Dungeons Guide Preset Export".equals(zipFile.getComment())) {
                    throw new IllegalArgumentException("File is not valid pathfind preset export");
                }

                {
                    UUID random = UUID.randomUUID();
                    ZipEntry zipEntry = zipFile.getEntry("preset.json");
                    if (zipEntry == null) {
                        throw new IllegalArgumentException("File is not valid pathfind preset export");
                    }
                    File presetExtractionTarget = new File(new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "presets"), random+".json");
                    try (InputStream inputStream = zipFile.getInputStream(zipEntry)) {
                        preset = PathfindPreset.loadFromStream(inputStream);
                        preset.setEditable(false);
                        preset.setPresetId(random.toString());
                        preset.setFile(presetExtractionTarget);
                    }
                    preset.markDirty();
                    preset.save();
                    PathfindPresetRegistry.getINSTANCE().register(preset);
                }

                List<String> targets = new ArrayList<>();
                long totalSize = 0;

                Enumeration<? extends ZipEntry> elements = zipFile.entries();
                while (elements.hasMoreElements()) {
                    ZipEntry zipEntry = elements.nextElement();
                    if (zipEntry.getName().startsWith("precalculations/")) {
                        targets.add(zipEntry.getName());
                        totalSize += zipEntry.getSize();
                    }
                }
                progress.removeProgress(openingFile);

                WidgetNotificationProgress.Progress extracting = new WidgetNotificationProgress.Progress("Extracting Precalculations 0/"+targets.size(), new AtomicLong(0), new AtomicLong(targets.size()), true);
                progress.addProgress(extracting);

                File importTarget = new File(new File(DungeonsGuide.getDungeonsGuide().getConfigDir(), "precalculations"), preset.getPresetId());
                if (!importTarget.exists())
                    importTarget.mkdirs();

                long usablespace = Files.getFileStore(importTarget.toPath()).getUsableSpace();
                if (usablespace < totalSize) {
                    throw new IllegalStateException(FileUtils.byteCountToDisplaySize(totalSize) + " of storage required but only " + FileUtils.byteCountToDisplaySize(usablespace) + " available");
                }

                List<File> extractions = new ArrayList<>();

                for (String s : targets) {
                    ZipEntry entry = zipFile.getEntry(s);
                    try (InputStream is = zipFile.getInputStream(entry)) {
                        String id = s.split("/")[1];
                        File extractTarget =  new File(importTarget, id);
                        if (PathfindPrecalculationRegistry.getINSTANCE().getById(id.split("\\.")[0]) == null) {
                            Files.copy(is, extractTarget.toPath());
                            extractions.add(extractTarget);
                        }
                        extracting.setMessage("Extracting Precalculations "+extracting.getCurrent().incrementAndGet()+"/"+extracting.getTotal().get());
                    }
                }

                progress.removeProgress(extracting);

                extracting = new WidgetNotificationProgress.Progress("Loading Precalculations 0/"+extractions.size(), new AtomicLong(0), new AtomicLong(targets.size()), true);
                progress.addProgress(extracting);
                for (File extraction : extractions) {
                    extracting.setMessage("Loading Precalculations "+extracting.getCurrent().incrementAndGet()+"/"+extracting.getTotal().get());
                    try {
                        PathfindPrecalculationRegistry.getINSTANCE().register(new PathfindPrecalculation(extraction));
                    } catch (Exception e) {
                        e.printStackTrace();
                        UUID uid = UUID.randomUUID();
                        FeatureRegistry.NOTIFICATIONS.getRootWidget().updateNotification(uid, new WidgetNotificationAutoClose(uid, Notification.builder()
                                .title("Error while loading precalculation")
                                .description(e.getMessage()+"\n Cause: "+extraction.getName())
                                .titleColor(0xFFFF0000).build(),5000));
                    }
                }

                progress.removeProgress(extracting);
            }

            FeatureRegistry.NOTIFICATIONS.getRootWidget().updateNotification(uuid, new WidgetNotificationAutoClose(uuid, Notification.builder()
                    .title("Successfully Imported Preset!")
                    .description("File: "+target.getAbsolutePath())
                    .titleColor(0xFF00FF00)
                    .build(), 5000));

            Minecraft.getInstance().execute(() -> {
                addPreset(preset);
            });
        } catch (Exception e) {
            e.printStackTrace();
            FeatureRegistry.NOTIFICATIONS.getRootWidget().updateNotification(uuid, new WidgetNotificationAutoClose(uuid, Notification.builder()
                    .title("Error while importing preset")
                    .description(e.getMessage())
                    .titleColor(0xFFFF0000).build(),30000));
        }
    }

    public void addPreset(PathfindPreset preset) {
        WidgetPreset widgetPreset = new WidgetPreset(preset, this);
        presetApi.getValue().addWidget(widgetPreset);
        widgetPresetList.add(widgetPreset);

        edit(widgetPreset);
    }

    public void edit(WidgetPreset widgetPreset) {
        for (WidgetPreset preset : widgetPresetList) {
            preset.setSelected(false);
        }
        if (widgetPreset != null) {
            widgetPreset.setSelected(true);
            presetVisibility.setValue("true");
            viewPreset.setValue(new WidgetViewPreset(widgetPreset.getPreset(), this));
        } else {
            presetVisibility.setValue("false");
            viewPreset.setValue(null);
        }
    }

    public void notifyDelete(PathfindPreset preset) {
        Iterator<WidgetPreset> presetIterator = widgetPresetList.iterator();
        while (presetIterator.hasNext()) {
            WidgetPreset preset1 = presetIterator.next();
            if (preset1.getPreset() == preset) {
                presetIterator.remove();
                presetApi.getValue().removeWidget(preset1);
                break;
            }
        }
        edit(null);
    }

    public void apply(PathfindPreset preset) {

        FeatureRegistry.SECRET_PRECALC_LIST.setSelectedPreset(preset);

        for (WidgetPreset widgetPreset : widgetPresetList) {
            widgetPreset.setSelected(widgetPreset.getPreset() == preset);
        }
    }

    public void update(PathfindPreset preset) {
        for (WidgetPreset widgetPreset : widgetPresetList) {
            if (widgetPreset.getPreset() == preset) {
                widgetPreset.update();
            }
        }
    }
}
