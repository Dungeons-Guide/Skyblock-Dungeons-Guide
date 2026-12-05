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

package kr.syeyoung.dungeonsguide.mod.chat;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.ComponentSerialization;
import kr.syeyoung.dungeonsguide.mod.events.impl.ClientTickEvent;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.FeatureCollectDiagnostics;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;
import org.apache.commons.lang3.tuple.Pair;
import kr.syeyoung.dungeonsguide.mod.events.impl.ChatReceivedEvent;
import kr.syeyoung.dungeonsguide.mod.events.ListenerPriority;
import kr.syeyoung.dungeonsguide.mod.events.annotations.SubscribeEvent;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.RollingRandomAccessFileAppender;
import org.apache.logging.log4j.core.appender.rolling.CompositeTriggeringPolicy;
import org.apache.logging.log4j.core.appender.rolling.DefaultRolloverStrategy;
import org.apache.logging.log4j.core.appender.rolling.OnStartupTriggeringPolicy;
import org.apache.logging.log4j.core.appender.rolling.TimeBasedTriggeringPolicy;
import org.apache.logging.log4j.core.config.AppenderRef;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.layout.PatternLayout;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.network.chat.Component;

public class ChatProcessor {
    public static final ChatProcessor INSTANCE = new ChatProcessor();

    private static final Logger logger = LogManager.getLogger("DG-ChatProcessor");
    private static final Logger chatLogger = LogManager.getLogger("DG-Chat");
    private ChatProcessor() {
        setupChatLog();
    }

    // logs/dungeonsguide-chat.log, rolled like vanilla's latest.log; not additive, so chat stays out of latest.log
    private static void setupChatLog() {
        if (!(LogManager.getContext(false) instanceof LoggerContext context)) return;
        Configuration config = context.getConfiguration();
        RollingRandomAccessFileAppender appender = RollingRandomAccessFileAppender.newBuilder()
                .setName("DG-Chat")
                .withFileName("logs/dungeonsguide-chat.log")
                .withFilePattern("logs/dungeonsguide-chat-%d{yyyy-MM-dd}-%i.log.gz")
                .withPolicy(CompositeTriggeringPolicy.createPolicy(OnStartupTriggeringPolicy.createPolicy(1), TimeBasedTriggeringPolicy.newBuilder().build()))
                .withStrategy(DefaultRolloverStrategy.newBuilder().withConfig(config).build())
                .setLayout(PatternLayout.newBuilder().withPattern("[%d{HH:mm:ss}] %msg%n").withConfiguration(config).build())
                .setConfiguration(config)
                .build();
        appender.start();
        config.addAppender(appender);
        LoggerConfig loggerConfig = LoggerConfig.newBuilder()
                .withLoggerName("DG-Chat")
                .withLevel(Level.INFO)
                .withAdditivity(false)
                .withRefs(new AppenderRef[]{AppenderRef.createAppenderRef("DG-Chat", null, null)})
                .withConfig(config)
                .build();
        loggerConfig.addAppender(appender, null, null);
        config.addLogger("DG-Chat", loggerConfig);
        context.updateLoggers();
    }

    private Queue<ChatSubscriber> chatSubscriberQueue = new ConcurrentLinkedQueue<>();
    private Queue<Pair<String, Runnable>> chatQueue = new ConcurrentLinkedQueue<>();


    public static void sendChatMessage(String message) {
        if (message.startsWith("/"))
            Minecraft.getInstance().getConnection().sendCommand(message.substring(1));
        else
            Minecraft.getInstance().getConnection().sendChat(message);
    }

    public void subscribe(ChatSubscriber chatSubscribed) {
        chatSubscriberQueue.add(chatSubscribed);
    }
    public void addToChatQueue(String chat, Runnable onSend, boolean noDupe) {
        if (noDupe && chatQueue.stream().anyMatch(a -> a.getLeft().trim().equalsIgnoreCase(chat.trim()))) return;
        chatQueue.add(Pair.of(chat, onSend));
    }


    private long minimumNext = 0;

    @SubscribeEvent
    public void onTick(ClientTickEvent clientTickEvent) {
        try {
            if (clientTickEvent.phase == ClientTickEvent.Phase.START && Minecraft.getInstance().player != null && minimumNext < System.currentTimeMillis()) {
                if (!chatQueue.isEmpty()) {
                    Pair<String, Runnable> tuple = chatQueue.poll();
                    sendChatMessage(tuple.getLeft());
                    if (tuple.getRight() != null)
                        tuple.getRight().run();
                    minimumNext = System.currentTimeMillis() + 700;
                    ChatTransmitter.sendDebugChat(Component.literal("Sending " + tuple.getLeft() + " Secretly"));
                }

            }
        } catch (Exception e) {
            FeatureCollectDiagnostics.queueSendLogAsync(e);
            e.printStackTrace();
        }
    }


    @SubscribeEvent(priority = ListenerPriority.FIRST, receiveCanceled = true)
    public void onMessage(ChatReceivedEvent chatReceivedEvent) {
        if (chatReceivedEvent.type == 2) return;
        DynamicOps<JsonElement> ops = Minecraft.getInstance().level == null ? JsonOps.INSTANCE
                : Minecraft.getInstance().level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        chatLogger.info("{} {}", chatReceivedEvent.type == 0 ? "chat" : "system", ComponentSerialization.CODEC.encodeStart(ops, chatReceivedEvent.message).getOrThrow());

        int processed = 0;
        int listened = 0;
        Map<String, Object> context = new HashMap<>();
        Iterator<ChatSubscriber> it = chatSubscriberQueue.iterator();
        while (it.hasNext()) {
            ChatSubscriber chatSubscribed = it.next();
            context.put("removed", processed);
            context.put("onceListenered", listened);
            try {
                ChatProcessResult chatProcessResult = chatSubscribed.process(chatReceivedEvent.message, context);
                if (chatProcessResult.isRemoveChat()) processed++;
                if (chatProcessResult.isRemoveListener()) listened++;

                if (chatProcessResult.isRemoveChat()) chatReceivedEvent.setRemoveRequested(true);
                if (chatProcessResult.isRemoveListener()) it.remove();
            } catch (Exception e) {
                FeatureCollectDiagnostics.queueSendLogAsync(e);
                e.printStackTrace();
            }
        }
    }


    @SubscribeEvent(priority = ListenerPriority.LAST)
    public void cancelMessage(ChatReceivedEvent chatReceivedEvent) {
        if (chatReceivedEvent.isRemoveRequested())
            chatReceivedEvent.setCanceled(true);
    }
}
