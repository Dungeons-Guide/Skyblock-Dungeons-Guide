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

import kr.syeyoung.dungeonsguide.loader.LoaderConfig;
import kr.syeyoung.dungeonsguide.loader.LoaderMeta;
import kr.syeyoung.dungeonsguide.loader.branch.BranchPayload;
import kr.syeyoung.dungeonsguide.loader.branch.BranchState;
import kr.syeyoung.dungeonsguide.loader.branch.Update;
import kr.syeyoung.dungeonsguide.loader.branch.UpdateBranch;
import kr.syeyoung.dungeonsguide.loader.branch.UpdateRetrieverUtil;
import kr.syeyoung.dungeonsguide.loader.branch.VersionManifest;
import kr.syeyoung.dungeonsguide.loader.exceptions.DungeonsGuideLoadingException;
import kr.syeyoung.dungeonsguide.loader.source.IDGSource;
import kr.syeyoung.dungeonsguide.loader.source.JarSource;
import kr.syeyoung.dungeonsguide.loader.source.LocalSource;
import kr.syeyoung.dungeonsguide.loader.source.RemoteSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ExecutionException;
import java.lang.reflect.InvocationTargetException;
import javax.swing.event.HyperlinkEvent;
import javax.swing.text.html.HTMLEditorKit;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class ChooserWindow implements AutoCloseable {
    private sealed interface ToWindow extends Serializable {}
    private record Branches(List<String> labels, String remoteError) implements ToWindow {}
    private record VersionsLoading(String branch) implements ToWindow {}
    private record Versions(List<String> labels, String remoteError) implements ToWindow {}
    private record Info(String version, String updateLog, boolean makeDefault, String notLoadableReason) implements ToWindow {}

    private sealed interface ToGame extends Serializable {}
    private record SelectBranch(int index) implements ToGame {}
    private record SelectVersion(int index) implements ToGame {}
    private record Back() implements ToGame {}
    private record Reload() implements ToGame {}
    private record Load(boolean makeDefault) implements ToGame {}
    private record Exit() implements ToGame {}

    private static final Color BACKGROUND = new Color(0x111111);
    private static final Color LIST_BACKGROUND = new Color(0x000000);
    private static final Color INFO_BACKGROUND = new Color(0x222222);
    private static final Color REASON = new Color(0xFFAAAA);
    private static final Set<String> LINK_HOSTS = Set.of("discord.gg", "discord.com", "github.com", "modrinth.com");
    private static final Color ACTION_BACKGROUND = new Color(0x22, 0x22, 0x22, 0xCC);

    private final ForkedJvm jvm;

    public ChooserWindow() throws IOException {
        jvm = new ForkedJvm(ChooserWindow.class);
    }

    public IDGSource choose(Path extractDir, LoaderConfig config, BranchState state) throws IOException, DungeonsGuideLoadingException {
        Logger logger = LogManager.getLogger("DungeonsGuideLoader");
        Parser markdown = Parser.builder().build();
        HtmlRenderer html = HtmlRenderer.builder().escapeHtml(true).build();
        List<Object> branches = new ArrayList<>();
        List<Update> versions = new ArrayList<>();
        UpdateBranch shownBranch = null;
        boolean versionsShown = false;
        boolean reloadBranches = true;
        boolean reloadVersions = false;
        Object selected = null;
        UpdateBranch selectedBranch = null;
        boolean selectedLatest = false;
        while (true) {
            if (reloadBranches) {
                branches.clear();
                if (ChooserWindow.class.getResource(LocalSource.CLASS) != null) branches.add("Local");
                if (ChooserWindow.class.getResource(JarSource.BUNDLED) != null) branches.add("Jar");
                String remoteError = null;
                try {
                    List<UpdateBranch> remote = UpdateRetrieverUtil.getUpdateBranches().stream().filter(a -> "mod".equals(a.manifest().optString("kind"))).toList();
                    BranchPayload.verifyAll(remote, state);
                    branches.addAll(remote.stream().filter(UpdateBranch::canDownload).toList());
                } catch (Exception e) {
                    logger.warn("Failed to get the remote branches", e);
                    remoteError = "Remote Error\n\n" + e.getClass().getName() + ": " + e.getMessage();
                    List<String> cachedBranches = new ArrayList<>();
                    for (UpdateRetrieverUtil.VersionInfo cached : RemoteSource.listCached(extractDir)) {
                        if (cachedBranches.contains(cached.branch().key())) continue;
                        cachedBranches.add(cached.branch().key());
                        branches.add(cached.branch());
                    }
                }
                jvm.send(new Branches(branches.stream().map(branch -> branch instanceof UpdateBranch updateBranch ? "Remote: " + updateBranch.name() : (String) branch).toList(), remoteError));
                reloadBranches = false;
            }
            if (reloadVersions) {
                versions.clear();
                String remoteError = null;
                try {
                    Instant before = null;
                    while (versions.size() < 20) {
                        List<Update> page = UpdateRetrieverUtil.getVersions(shownBranch.key(), 20, before);
                        if (page.isEmpty()) break;
                        for (Update update : page) {
                            try {
                                if (VersionManifest.of(update.manifest()).findJar(LoaderMeta.PLATFORM, LoaderMeta.MINECRAFT) != null) versions.add(update);
                            } catch (RuntimeException e) {
                                logger.warn("Skipping {}/{}", shownBranch.key(), update.name(), e);
                            }
                        }
                        before = page.get(page.size() - 1).releasedAt();
                    }
                } catch (Exception e) {
                    logger.warn("Failed to get the versions of {}", shownBranch.key(), e);
                    remoteError = "Remote Error";
                    versions.clear();
                    String branchKey = shownBranch.key();
                    RemoteSource.listCached(extractDir).stream()
                            .filter(a -> a.branch().key().equals(branchKey))
                            .map(UpdateRetrieverUtil.VersionInfo::update)
                            .filter(a -> {
                                try {
                                    return VersionManifest.of(a.manifest()).findJar(LoaderMeta.PLATFORM, LoaderMeta.MINECRAFT) != null;
                                } catch (RuntimeException e2) {
                                    logger.warn("Skipping the cached {}/{}", branchKey, a.name(), e2);
                                    return false;
                                }
                            })
                            .sorted(Comparator.comparing(Update::releasedAt).reversed())
                            .forEach(versions::add);
                }
                List<String> labels = new ArrayList<>();
                if (!versions.isEmpty()) labels.add("Latest");
                for (Update update : versions)
                    labels.add(update.name());
                jvm.send(new Versions(labels, remoteError));
                reloadVersions = false;
            }

            switch ((ToGame) jvm.read()) {
                case SelectBranch select -> {
                    Object branch = branches.get(select.index());
                    if (branch instanceof UpdateBranch updateBranch) {
                        shownBranch = updateBranch;
                        versionsShown = true;
                        reloadVersions = true;
                        jvm.send(new VersionsLoading(updateBranch.name()));
                        continue;
                    }
                    selected = branch;
                    jvm.send(new Info("Local".equals(branch) ? "Local (Classes)" : "Local (Jar)", "", true, null));
                }
                case SelectVersion select -> {
                    selectedLatest = select.index() == 0;
                    Update update = versions.get(selectedLatest ? 0 : select.index() - 1);
                    selected = update;
                    selectedBranch = shownBranch;
                    VersionManifest manifest = VersionManifest.of(update.manifest());
                    String reason = null;
                    if (manifest.loaderVersion() > LoaderMeta.LOADER_VERSION)
                        reason = "This version of Dungeons Guide requires loader version: " + manifest.loaderVersion() + " But current loader version: " + LoaderMeta.LOADER_VERSION;
                    else if (manifest.mandatory() < state.getMandatory(selectedBranch.key()))
                        reason = "This version of Dungeons Guide is below the required version: " + manifest.mandatory() + " But " + selectedBranch.name() + " requires: " + state.getMandatory(selectedBranch.key());
                    jvm.send(new Info((selectedLatest ? "Latest :: " : "") + selectedBranch.name() + "/" + update.name(), html.render(markdown.parse(manifest.changelog())), selectedLatest, reason));
                }
                case Back ignored -> versionsShown = false;
                case Reload ignored -> {
                    if (versionsShown) reloadVersions = true;
                    else reloadBranches = true;
                }
                case Load load -> {
                    jvm.close();
                    IDGSource source;
                    if (selected instanceof Update update) source = new RemoteSource(selectedBranch, update, extractDir, state);
                    else if ("Local".equals(selected)) source = new LocalSource();
                    else source = new JarSource(extractDir, state);
                    if (load.makeDefault()) {
                        config.setModsource(source.sourceName());
                        if (selected instanceof Update update) {
                            config.setRemoteBranch(selectedBranch.key());
                            config.setRemoteVersion(selectedLatest ? "latest" : update.name());
                        }
                        config.save();
                    }
                    return source;
                }
                case Exit ignored -> {
                    return null;
                }
            }
        }
    }

    @Override
    public void close() {
        jvm.close();
    }

    public static void main(String[] args) throws IOException, ClassNotFoundException, InterruptedException, ExecutionException, InvocationTargetException {
        ObjectOutputStream out = new ObjectOutputStream(System.out);
        out.flush();
        System.setOut(System.err);
        ObjectInputStream in = new ObjectInputStream(System.in);
        Consumer<ToGame> send = message -> {
            synchronized (out) {
                try {
                    out.writeObject(message);
                    out.flush();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        };
        FutureTask<View> created = new FutureTask<>(() -> new View(send));
        EventQueue.invokeAndWait(created);
        View view = created.get();

        while (true) {
            ToWindow message;
            try {
                message = (ToWindow) in.readObject();
            } catch (EOFException ignored) {
                break;
            }
            switch (message) {
                case Branches branches -> EventQueue.invokeLater(() -> {
                    view.branchList.removeAll();
                    GridBagConstraints branchRow = new GridBagConstraints();
                    branchRow.gridx = 0;
                    branchRow.weightx = 1;
                    branchRow.fill = GridBagConstraints.HORIZONTAL;
                    branchRow.insets = new Insets(10, 0, 0, 0);
                    for (int i = 0; i < branches.labels().size(); i++) {
                        int index = i;
                        RoundButton branchButton = new RoundButton(branches.labels().get(i), () -> send.accept(new SelectBranch(index)));
                        branchButton.setPreferredSize(new Dimension(1, 30));
                        view.branchList.add(branchButton, branchRow);
                    }
                    if (branches.remoteError() != null) view.branchList.add(new Text(branches.remoteError(), SwingConstants.CENTER, Integer.MAX_VALUE), branchRow);
                    if (branches.labels().isEmpty() && branches.remoteError() == null) view.branchList.add(new JLabel("Seems Empty", SwingConstants.CENTER), branchRow);
                    view.branchCards.show(view.branchContent, "loaded");
                    view.branchScroll.getVerticalScrollBar().setValue(0);
                    if (view.branchList.getComponentCount() > 0) view.branchList.getComponent(0).requestFocusInWindow();
                    view.branchList.revalidate();
                    view.branchList.repaint();
                });
                case VersionsLoading loading -> EventQueue.invokeLater(() -> {
                    view.versionsTitle.setText("Versions (" + loading.branch() + ")");
                    view.versionCards.show(view.versionContent, "loading");
                    view.listCards.show(view.list, "version");
                });
                case Versions versions -> EventQueue.invokeLater(() -> {
                    view.versionList.removeAll();
                    GridBagConstraints versionRow = new GridBagConstraints();
                    versionRow.gridx = 0;
                    versionRow.weightx = 1;
                    versionRow.fill = GridBagConstraints.HORIZONTAL;
                    versionRow.insets = new Insets(10, 0, 0, 0);
                    for (int i = 0; i < versions.labels().size(); i++) {
                        int index = i;
                        RoundButton versionButton = new RoundButton(versions.labels().get(i), () -> send.accept(new SelectVersion(index)));
                        versionButton.setPreferredSize(new Dimension(1, 30));
                        view.versionList.add(versionButton, versionRow);
                    }
                    if (versions.remoteError() != null) view.versionList.add(new Text(versions.remoteError(), SwingConstants.CENTER, Integer.MAX_VALUE), versionRow);
                    if (versions.labels().isEmpty() && versions.remoteError() == null) view.versionList.add(new JLabel("Seems Empty", SwingConstants.CENTER), versionRow);
                    view.versionCards.show(view.versionContent, "loaded");
                    view.versionScroll.getVerticalScrollBar().setValue(0);
                    if (view.versionList.getComponentCount() > 0) view.versionList.getComponent(0).requestFocusInWindow();
                    view.versionList.revalidate();
                    view.versionList.repaint();
                });
                case Info versionInfo -> EventQueue.invokeLater(() -> {
                    view.version.setText("Version: " + versionInfo.version());
                    view.updateLog.setText(versionInfo.updateLog());
                    view.makeDefault.setSelected(versionInfo.makeDefault());
                    view.reason.setText(versionInfo.notLoadableReason() == null ? "" : versionInfo.notLoadableReason());
                    view.actionCards.show(view.actions, versionInfo.notLoadableReason() == null ? "loadable" : "notloadable");
                    view.infoCards.show(view.info, "show");
                    view.detailsScroll.getVerticalScrollBar().setValue(0);
                    view.shown.revalidate();
                    view.shown.repaint();
                });
            }
        }
        EventQueue.invokeAndWait(view.frame::dispose);
        System.exit(0);
    }

    private static class View {
        private final JFrame frame;
        private final CardLayout listCards;
        private final JPanel list;
        private final CardLayout branchCards;
        private final JPanel branchContent;
        private final JPanel branchList;
        private final ScrollablePanel branchScroll;
        private final CardLayout versionCards;
        private final JPanel versionContent;
        private final JPanel versionList;
        private final ScrollablePanel versionScroll;
        private final JLabel versionsTitle;
        private final JLabel version;
        private final JEditorPane updateLog;
        private final ScrollablePanel detailsScroll;
        private final CardLayout actionCards;
        private final JPanel actions;
        private final SimpleToggleButton makeDefault;
        private final Text reason;
        private final JPanel shown;
        private final CardLayout infoCards;
        private final JPanel info;

        View(Consumer<ToGame> send) throws IOException {
            Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
            Font header = font.deriveFont(32f);
            UIManager.put("Label.font", font);
            UIManager.put("Panel.font", font);
            UIManager.put("Panel.foreground", Color.WHITE);
            UIManager.put("Label.foreground", Color.WHITE);

            frame = new JFrame("Dungeons Guide");
            Image icon = ImageIO.read(ChooserWindow.class.getResource("/darklogo.png"));
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) Taskbar.getTaskbar().setIconImage(icon);
            frame.setIconImage(icon);
            frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            JPanel root = (JPanel) frame.getContentPane();
            root.setBackground(BACKGROUND);
            root.setForeground(Color.WHITE);
            root.setFont(font);

            listCards = new CardLayout();
            list = new JPanel(listCards);
            list.setBackground(LIST_BACKGROUND);
            list.setPreferredSize(new Dimension(1, 1));

            branchCards = new CardLayout();
            branchContent = new JPanel(branchCards);
            branchContent.setOpaque(false);
            JPanel branchLoading = new JPanel(new GridBagLayout());
            branchLoading.setOpaque(false);
            branchLoading.add(new JLabel("Loading..."));
            branchContent.add(new Padding(new Insets(0, 20, 0, 20), branchLoading), "loading");
            branchList = new JPanel(new GridBagLayout());
            branchList.setOpaque(false);
            branchScroll = new ScrollablePanel(new Padding(new Insets(0, 20, 0, 20), branchList));
            branchContent.add(branchScroll, "loaded");
            RoundButton branchReload = new RoundButton("Reload", () -> {
                branchCards.show(branchContent, "loading");
                send.accept(new Reload());
            });
            branchReload.setPreferredSize(new Dimension(1, 40));
            JPanel branchView = new JPanel(new BorderLayout());
            branchView.setOpaque(false);
            branchView.add(new Padding(new Insets(20, 20, 10, 20), new JLabel("Available Versions")), BorderLayout.NORTH);
            branchView.add(branchContent, BorderLayout.CENTER);
            branchView.add(new Padding(new Insets(10, 20, 20, 20), branchReload), BorderLayout.SOUTH);
            list.add(branchView, "branch");

            versionCards = new CardLayout();
            versionContent = new JPanel(versionCards);
            versionContent.setOpaque(false);
            JPanel versionLoading = new JPanel(new GridBagLayout());
            versionLoading.setOpaque(false);
            versionLoading.add(new JLabel("Loading..."));
            versionContent.add(new Padding(new Insets(0, 20, 0, 20), versionLoading), "loading");
            versionList = new JPanel(new GridBagLayout());
            versionList.setOpaque(false);
            versionScroll = new ScrollablePanel(new Padding(new Insets(0, 20, 0, 20), versionList));
            versionContent.add(versionScroll, "loaded");
            RoundButton versionReload = new RoundButton("Reload", () -> {
                versionCards.show(versionContent, "loading");
                send.accept(new Reload());
            });
            versionReload.setPreferredSize(new Dimension(1, 40));
            RoundButton goBack = new RoundButton("Go Back", () -> {
                listCards.show(list, "branch");
                send.accept(new Back());
            });
            goBack.setPreferredSize(new Dimension(100, 22));
            versionsTitle = new JLabel("", SwingConstants.CENTER);
            JPanel goBackRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            goBackRow.setOpaque(false);
            goBackRow.add(goBack);
            JPanel versionTop = new JPanel(new BorderLayout());
            versionTop.setOpaque(false);
            versionTop.add(new Padding(new Insets(10, 10, 0, 20), goBackRow), BorderLayout.NORTH);
            versionTop.add(new Padding(new Insets(10, 20, 10, 20), versionsTitle), BorderLayout.SOUTH);
            JPanel versionView = new JPanel(new BorderLayout());
            versionView.setOpaque(false);
            versionView.add(versionTop, BorderLayout.NORTH);
            versionView.add(versionContent, BorderLayout.CENTER);
            versionView.add(new Padding(new Insets(10, 20, 20, 20), versionReload), BorderLayout.SOUTH);
            list.add(versionView, "version");

            version = new JLabel();
            updateLog = new JEditorPane("text/html", "");
            updateLog.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true);
            ((HTMLEditorKit) updateLog.getEditorKit()).getStyleSheet().addRule("a { color: #6FA8DC; }");
            updateLog.setFont(font);
            updateLog.setForeground(Color.WHITE);
            updateLog.setEditable(false);
            updateLog.setOpaque(false);
            updateLog.getAccessibleContext().setAccessibleName("Update log");
            updateLog.addHyperlinkListener(e -> {
                if (e.getEventType() != HyperlinkEvent.EventType.ACTIVATED) return;
                if (e.getURL() == null || !e.getURL().getProtocol().equals("https") || !LINK_HOSTS.contains(e.getURL().getHost())) return;
                try {
                    Desktop.getDesktop().browse(e.getURL().toURI());
                } catch (Exception ex) {
                    throw new IllegalStateException("Failed to open " + e.getURL(), ex);
                }
            });
            JLabel versionInfoTitle = new JLabel("Version Info");
            versionInfoTitle.setFont(header);
            JPanel versionInfoLine = new JPanel();
            versionInfoLine.setBackground(Color.WHITE);
            versionInfoLine.setPreferredSize(new Dimension(1, 2));
            JLabel updateLogTitle = new JLabel("Update log");
            updateLogTitle.setFont(header);
            JPanel updateLogLine = new JPanel();
            updateLogLine.setBackground(Color.WHITE);
            updateLogLine.setPreferredSize(new Dimension(1, 2));

            JPanel details = new JPanel(new GridBagLayout());
            details.setOpaque(false);
            GridBagConstraints detail = new GridBagConstraints();
            detail.gridx = 0;
            detail.weightx = 1;
            detail.fill = GridBagConstraints.HORIZONTAL;
            details.add(versionInfoTitle, detail);
            detail.insets = new Insets(10, 0, 10, 0);
            details.add(versionInfoLine, detail);
            detail.insets = new Insets(0, 0, 20, 0);
            details.add(version, detail);
            detail.insets = new Insets(0, 0, 0, 0);
            details.add(updateLogTitle, detail);
            detail.insets = new Insets(10, 0, 10, 0);
            details.add(updateLogLine, detail);
            detail.insets = new Insets(0, 0, 50, 0);
            details.add(updateLog, detail);
            detailsScroll = new ScrollablePanel(new Padding(new Insets(20, 20, 20, 20), details));

            actionCards = new CardLayout();
            actions = new JPanel(actionCards);
            actions.setOpaque(false);
            makeDefault = new SimpleToggleButton("Make this version default", true);
            makeDefault.setPreferredSize(new Dimension(80, 30));
            RoundButton load = new RoundButton("Load", () -> send.accept(new Load(makeDefault.isSelected())));
            load.setPreferredSize(new Dimension(80, 30));
            JPanel loadable = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            loadable.setOpaque(false);
            JLabel makeDefaultLabel = new JLabel("Make this version default");
            makeDefaultLabel.setLabelFor(makeDefault);
            loadable.add(makeDefaultLabel);
            loadable.add(makeDefault);
            loadable.add(load);
            reason = new Text("", SwingConstants.LEFT, 400);
            reason.setForeground(REASON);
            JPanel notLoadable = new JPanel(new BorderLayout());
            notLoadable.setOpaque(false);
            notLoadable.add(reason, BorderLayout.CENTER);
            actions.add(loadable, "loadable");
            actions.add(notLoadable, "notloadable");
            JPanel actionBox = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    g.setColor(ACTION_BACKGROUND);
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            };
            actionBox.setOpaque(false);
            actionBox.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            actionBox.add(actions, BorderLayout.CENTER);

            shown = new JPanel(null) {
                @Override
                public void doLayout() {
                    Dimension size = actionBox.getPreferredSize();
                    actionBox.setBounds(getWidth() - size.width - 16, getHeight() - size.height - 16, size.width, size.height);
                    detailsScroll.setBounds(0, 0, getWidth(), getHeight());
                }

                @Override
                public boolean isOptimizedDrawingEnabled() {
                    return false;
                }
            };
            shown.setOpaque(false);
            shown.add(actionBox);
            shown.add(detailsScroll);

            infoCards = new CardLayout();
            info = new JPanel(infoCards);
            info.setBackground(INFO_BACKGROUND);
            info.setPreferredSize(new Dimension(1, 1));
            JPanel hidden = new JPanel();
            hidden.setOpaque(false);
            info.add(hidden, "hide");
            info.add(shown, "show");

            JPanel row = new JPanel(new GridBagLayout());
            row.setOpaque(false);
            GridBagConstraints cell = new GridBagConstraints();
            cell.fill = GridBagConstraints.BOTH;
            cell.weighty = 1;
            cell.weightx = 1;
            row.add(list, cell);
            cell.weightx = 2;
            row.add(info, cell);

            RoundButton playWithout = new RoundButton("Play without Dungeons Guide", () -> send.accept(new Exit()));
            playWithout.setPreferredSize(new Dimension(400, 40));

            JPanel column = new JPanel(new GridBagLayout());
            column.setOpaque(false);
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.BOTH;
            constraints.insets = new Insets(20, 0, 20, 0);
            column.add(new JLabel("Please choose a version to load", SwingConstants.CENTER), constraints);
            constraints.weighty = 1;
            constraints.insets = new Insets(0, 0, 0, 0);
            column.add(new ConstrainedBox(1200, Integer.MAX_VALUE, new Padding(new Insets(0, 20, 0, 20), row)), constraints);
            constraints.weighty = 0;
            constraints.fill = GridBagConstraints.NONE;
            constraints.insets = new Insets(30, 0, 20, 0);
            column.add(playWithout, constraints);
            root.add(new ConstrainedBox(Integer.MAX_VALUE, 900, column));

            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    send.accept(new Exit());
                }
            });
            Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            frame.setSize(Math.min(1300, screen.width * 9 / 10), Math.min(1000, screen.height * 9 / 10));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            frame.toFront();
        }
    }
}
