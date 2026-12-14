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

public class MandatoryUpdateWindow implements AutoCloseable {
    private sealed interface ToGame extends Serializable {}
    private record Continue() implements ToGame {}

    private static final Color BACKGROUND = new Color(0x111111);

    private final ForkedJvm jvm;

    public MandatoryUpdateWindow() throws IOException {
        jvm = new ForkedJvm(MandatoryUpdateWindow.class);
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

        FutureTask<View> created = new FutureTask<>(() -> new View(onContinue));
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

        View(Runnable onContinue) throws IOException {
            Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
            UIManager.put("Label.font", font);
            UIManager.put("Panel.font", font);
            UIManager.put("Panel.foreground", Color.WHITE);
            UIManager.put("Label.foreground", Color.WHITE);

            frame = new JFrame("Dungeons Guide Mandatory Update!");
            Image icon = ImageIO.read(MandatoryUpdateWindow.class.getResource("/darklogo.png"));
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) Taskbar.getTaskbar().setIconImage(icon);
            frame.setIconImage(icon);
            frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            JPanel root = (JPanel) frame.getContentPane();
            root.setBackground(BACKGROUND);
            root.setForeground(Color.WHITE);
            root.setFont(font);

            JEditorPane message = new JEditorPane("text/html", "Your version of Dungeons Guide requires a mandatory update!<br/><br/>" +
                    "Join our discord at <a href=\"https://discord.gg/vuGsXhY5Bv\">https://discord.gg/vuGsXhY5Bv</a><br/>" +
                    "Github at <a href=\"https://github.com/Dungeons-Guide/Skyblock-Dungeons-Guide\">https://github.com/Dungeons-Guide/Skyblock-Dungeons-Guide</a>");
            message.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true);
            ((HTMLEditorKit) message.getEditorKit()).getStyleSheet().addRule("a { color: #6FA8DC; }");
            message.setFont(font);
            message.setForeground(Color.WHITE);
            message.setEditable(false);
            message.setOpaque(false);
            message.addHyperlinkListener(e -> {
                if (e.getEventType() != HyperlinkEvent.EventType.ACTIVATED) return;
                try {
                    Desktop.getDesktop().browse(e.getURL().toURI());
                } catch (Exception ex) {
                    throw new IllegalStateException("Failed to open " + e.getURL(), ex);
                }
            });

            RoundButton continueButton = new RoundButton("Continue", onContinue);
            continueButton.setPreferredSize(new Dimension(200, 40));
            JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
            buttonRow.setOpaque(false);
            buttonRow.add(continueButton);

            JPanel column = new JPanel(new BorderLayout(0, 20));
            column.setOpaque(false);
            column.add(message, BorderLayout.CENTER);
            column.add(buttonRow, BorderLayout.SOUTH);
            root.add(new Padding(new Insets(30, 30, 20, 30), column));

            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    onContinue.run();
                }
            });
            frame.setSize(760, 300);
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            frame.toFront();
        }
    }
}
