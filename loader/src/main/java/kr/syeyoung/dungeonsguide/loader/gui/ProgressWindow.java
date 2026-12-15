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

import javax.imageio.ImageIO;
import javax.swing.*;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ExecutionException;
import java.lang.reflect.InvocationTargetException;
import java.awt.*;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.List;

public class ProgressWindow implements AutoCloseable {
    public record Bar(String name, String title, int step, int steps) implements Serializable {}

    private sealed interface ToWindow extends Serializable {}
    private record Bars(List<Bar> bars) implements ToWindow {}

    private static final Color BACKGROUND = new Color(0x111111);
    private static final Color BAR_BACKGROUND = new Color(0x222222);
    private static final Color BAR = new Color(0x1E387A);

    private final ForkedJvm jvm;

    public ProgressWindow() throws IOException {
        jvm = new ForkedJvm(ProgressWindow.class);
    }

    public void show(List<Bar> bars) throws IOException {
        jvm.send(new Bars(bars));
    }

    @Override
    public void close() {
        jvm.close();
    }

    public static void main(String[] args) throws IOException, ClassNotFoundException, InterruptedException, ExecutionException, InvocationTargetException {
        System.setOut(System.err);
        ObjectInputStream in = new ObjectInputStream(System.in);
        FutureTask<View> created = new FutureTask<>(View::new);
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
                case Bars update -> EventQueue.invokeLater(() -> {
                    view.bars.removeAll();
                    for (Bar bar : update.bars()) {
                        JPanel row = new JPanel(new GridLayout(3, 1, 0, 4));
                        row.setOpaque(false);
                        row.add(new JLabel(bar.name()));
                        row.add(new JLabel(bar.title()));
                        row.add(new JComponent() {
                            @Override
                            protected void paintComponent(Graphics g) {
                                g.setColor(BAR_BACKGROUND);
                                g.fillRect(0, 0, getWidth(), getHeight());
                                g.setColor(BAR);
                                g.fillRect(0, 0, bar.steps() == 0 ? 0 : getWidth() * bar.step() / bar.steps(), getHeight());
                            }
                        });
                        view.bars.add(row);
                    }
                    view.frame.setSize(640, 80 + update.bars().size() * 120);
                    view.frame.setLocationRelativeTo(null);
                    view.bars.revalidate();
                    view.bars.repaint();
                    view.frame.setVisible(true);
                });
            }
        }
        EventQueue.invokeAndWait(view.frame::dispose);
        System.exit(0);
    }

    private static class View {
        private final JFrame frame;
        private final JPanel bars;

        View() throws IOException {
            Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
            UIManager.put("Label.font", font);
            UIManager.put("Panel.font", font);
            UIManager.put("Panel.foreground", Color.WHITE);
            UIManager.put("Label.foreground", Color.WHITE);

            frame = new JFrame("Dungeons Guide");
            Image icon = ImageIO.read(ProgressWindow.class.getResource("/darklogo.png"));
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) Taskbar.getTaskbar().setIconImage(icon);
            frame.setIconImage(icon);
            frame.setUndecorated(true);
            frame.setResizable(false);
            JPanel root = (JPanel) frame.getContentPane();
            root.setBackground(BACKGROUND);
            root.setLayout(new BorderLayout(20, 0));
            JLabel logo = new JLabel(new ImageIcon(icon.getScaledInstance(64, 64, Image.SCALE_SMOOTH)));
            logo.setVerticalAlignment(SwingConstants.TOP);
            root.add(new Padding(new Insets(20, 20, 0, 0), logo), BorderLayout.WEST);
            JPanel content = new JPanel(new BorderLayout(0, 15));
            content.setOpaque(false);
            JLabel title = new JLabel("Dungeons Guide");
            title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
            content.add(title, BorderLayout.NORTH);
            bars = new JPanel(new GridLayout(0, 1, 0, 20));
            bars.setOpaque(false);
            content.add(bars, BorderLayout.CENTER);
            root.add(new Padding(new Insets(20, 0, 20, 20), content), BorderLayout.CENTER);
        }
    }
}
