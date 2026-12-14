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
import java.awt.datatransfer.StringSelection;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintWriter;
import java.io.Serializable;
import java.io.StringWriter;
import java.io.UncheckedIOException;

public class ErrorWindow implements AutoCloseable {
    private sealed interface ToWindow extends Serializable {}
    private record Show(String stacktrace) implements ToWindow {}

    private sealed interface ToGame extends Serializable {}
    private record Continue() implements ToGame {}

    private static final Color BACKGROUND = new Color(0x111111);
    private static final Color STACKTRACE_BACKGROUND = new Color(0x222222);
    private static final Color SELECTION = new Color(0x1E387A);

    private final ForkedJvm jvm;

    public ErrorWindow(Throwable cause) throws IOException {
        jvm = new ForkedJvm(ErrorWindow.class);
        StringWriter stacktrace = new StringWriter();
        cause.printStackTrace(new PrintWriter(stacktrace));
        jvm.send(new Show(stacktrace.toString().replace("\t", "    ")));
    }

    public void waitForContinue() throws IOException {
        switch ((ToGame) jvm.read()) {
            case Continue ignored -> {}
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
        String stacktrace = ((Show) in.readObject()).stacktrace();
        Runnable onContinue = () -> {
            synchronized (out) {
                try {
                    out.writeObject(new Continue());
                    out.flush();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        };

        FutureTask<View> created = new FutureTask<>(() -> new View(stacktrace, onContinue));
        EventQueue.invokeAndWait(created);
        View view = created.get();

        try {
            in.readObject();
        } catch (EOFException ignored) {
        }
        EventQueue.invokeAndWait(view.frame::dispose);
        System.exit(0);
    }

    private static class View {
        private final JFrame frame;

        View(String stacktrace, Runnable onContinue) throws IOException {
            Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
            UIManager.put("Label.font", font);
            UIManager.put("Panel.font", font);
            UIManager.put("Panel.foreground", Color.WHITE);
            UIManager.put("Label.foreground", Color.WHITE);

            frame = new JFrame("Dungeons Guide");
            Image icon = ImageIO.read(ErrorWindow.class.getResource("/darklogo.png"));
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) Taskbar.getTaskbar().setIconImage(icon);
            frame.setIconImage(icon);
            frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            JPanel root = (JPanel) frame.getContentPane();
            root.setBackground(BACKGROUND);
            root.setForeground(Color.WHITE);
            root.setFont(font);

            JPanel border = new JPanel(new BorderLayout());
            border.setBackground(STACKTRACE_BACKGROUND);
            border.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
            JTextArea stacktraceArea = new JTextArea(stacktrace);
            stacktraceArea.setEditable(false);
            stacktraceArea.setCaretPosition(0);
            stacktraceArea.setLineWrap(true);
            stacktraceArea.setWrapStyleWord(true);
            stacktraceArea.setOpaque(false);
            stacktraceArea.setFont(font);
            stacktraceArea.setForeground(Color.WHITE);
            stacktraceArea.setCaretColor(Color.WHITE);
            stacktraceArea.setSelectionColor(SELECTION);
            stacktraceArea.setSelectedTextColor(Color.WHITE);
            stacktraceArea.getAccessibleContext().setAccessibleName("Error log");
            border.add(new ScrollablePanel(new Padding(new Insets(10, 10, 10, 10), stacktraceArea)), BorderLayout.CENTER);

            JPanel column = new JPanel(new GridBagLayout());
            column.setOpaque(false);
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.BOTH;
            constraints.insets = new Insets(20, 0, 20, 0);
            column.add(new JLabel("Dungeons Guide has ran into error while loading or unloading", SwingConstants.CENTER), constraints);
            constraints.weighty = 1;
            constraints.insets = new Insets(0, 0, 0, 0);
            column.add(new ConstrainedBox(1200, Integer.MAX_VALUE, new Padding(new Insets(0, 20, 0, 20), border)), constraints);
            constraints.weighty = 0;
            constraints.fill = GridBagConstraints.NONE;
            constraints.insets = new Insets(30, 0, 20, 0);
            RoundButton continueButton = new RoundButton("Continue", onContinue);
            continueButton.setPreferredSize(new Dimension(200, 40));
            column.add(continueButton, constraints);

            // TODO: dg4.0 showed a "Successfully Copied!" notification
            RoundButton copyLog = new RoundButton("Copy Log", () -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(stacktrace), null));
            ConstrainedBox content = new ConstrainedBox(Integer.MAX_VALUE, 900, column);
            JPanel layers = new JPanel(null) {
                @Override
                public void doLayout() {
                    copyLog.setBounds(0, getHeight() - 40, 200, 40);
                    content.setBounds(0, 0, getWidth(), getHeight());
                }

                @Override
                public boolean isOptimizedDrawingEnabled() {
                    return false;
                }
            };
            layers.setOpaque(false);
            layers.add(copyLog);
            layers.add(content);
            root.add(layers);

            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    onContinue.run();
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
