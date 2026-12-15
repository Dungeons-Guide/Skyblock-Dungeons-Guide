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
import java.lang.reflect.InvocationTargetException;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.io.UncheckedIOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class SplashWindow implements AutoCloseable {
    private sealed interface ToWindow extends Serializable {}
    private record Show(String text, String warning, boolean choosable) implements ToWindow {}
    private record Ask(long showMillis) implements ToWindow {}

    private sealed interface ToGame extends Serializable {}
    private record Choose(boolean choose) implements ToGame {}

    private final ForkedJvm jvm;

    public SplashWindow(String text, String warning, boolean choosable) throws IOException {
        jvm = new ForkedJvm(SplashWindow.class);
        jvm.send(new Show(text, warning, choosable));
    }

    public boolean waitForChoose(long showMillis, long timeoutMillis) throws IOException {
        jvm.send(new Ask(showMillis));
        CompletableFuture<Object> answer = CompletableFuture.supplyAsync(() -> {
            try {
                return jvm.read();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        try {
            return switch ((ToGame) answer.get(timeoutMillis, TimeUnit.MILLISECONDS)) {
                case Choose choose -> choose.choose();
            };
        } catch (TimeoutException e) {
            throw new IOException("The splash did not answer in " + timeoutMillis + "ms", e);
        } catch (ExecutionException | InterruptedException e) {
            throw new IOException(e);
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
        AtomicBoolean answered = new AtomicBoolean();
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

        Show show = (Show) in.readObject();
        FutureTask<View> created = new FutureTask<>(() -> new View(show, answered, send));
        EventQueue.invokeAndWait(created);
        View view = created.get();

        try {
            Ask ask = (Ask) in.readObject();
            Thread.sleep(ask.showMillis());
            if (answered.compareAndSet(false, true)) send.accept(new Choose(false));
            in.readObject();
        } catch (EOFException ignored) {
        }
        EventQueue.invokeAndWait(view.frame::dispose);
        System.exit(0);
    }

    private static class View {
        private final JFrame frame;

        View(Show show, AtomicBoolean answered, Consumer<ToGame> send) throws IOException {
            Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
            UIManager.put("Label.font", font);
            UIManager.put("Panel.font", font);
            UIManager.put("Panel.foreground", Color.WHITE);
            UIManager.put("Label.foreground", Color.WHITE);

            frame = new JFrame("Dungeons Guide");
            Image icon = ImageIO.read(SplashWindow.class.getResource("/darklogo.png"));
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) Taskbar.getTaskbar().setIconImage(icon);
            frame.setIconImage(icon);
            frame.setUndecorated(true);
            frame.setResizable(false);
            JPanel root = (JPanel) frame.getContentPane();
            root.setBackground(new Color(0x111111));
            root.setLayout(new BorderLayout(20, 0));
            JLabel logo = new JLabel(new ImageIcon(icon.getScaledInstance(64, 64, Image.SCALE_SMOOTH)));
            logo.setVerticalAlignment(SwingConstants.TOP);
            root.add(new Padding(new Insets(20, 20, 0, 0), logo), BorderLayout.WEST);
            JPanel lines = new JPanel(new GridLayout(0, 1));
            lines.setOpaque(false);
            JLabel title = new JLabel("Dungeons Guide");
            title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
            lines.add(title);
            lines.add(new JLabel(show.text()));
            if (show.warning() != null) {
                JLabel warning = new JLabel(show.warning());
                warning.setForeground(new Color(0xFFAA00));
                lines.add(warning);
            }
            if (show.choosable()) {
                JLabel hint = new JLabel("Hold Shift to choose version");
                hint.setForeground(new Color(0xAAAAAA));
                lines.add(hint);
            }
            root.add(new Padding(new Insets(15, 0, 15, 20), lines), BorderLayout.CENTER);
            frame.setSize(560, 40 + 30 * lines.getComponentCount());
            frame.setLocationRelativeTo(null);
            if (show.choosable()) {
                KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
                    if (e.getID() != KeyEvent.KEY_PRESSED || e.getKeyCode() != KeyEvent.VK_SHIFT) return false;
                    if (answered.compareAndSet(false, true)) send.accept(new Choose(true));
                    return false;
                });
            }
            frame.setVisible(true);
            frame.toFront();
            frame.requestFocus();
        }
    }
}
