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

package kr.syeyoung.dungeonsguide.mod.online.realtime;

import com.google.common.base.Throwables;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.protobuf.InvalidProtocolBufferException;
import io.sentry.BaggageHeader;
import io.sentry.Sentry;
import io.sentry.SentryTraceHeader;
import io.sentry.W3CTraceparentHeader;
import kr.syeyoung.dungeonsguide.mod.online.auth.AuthManager;
import kr.syeyoung.dungeonsguide.mod.online.privacy.ConsentManager;
import kr.syeyoung.dungeonsguide.mod.events.impl.AuthChangedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.ConsentChangedEvent;
import kr.syeyoung.dungeonsguide.mod.online.privacy.WidgetConsentOnline;
import kr.syeyoung.dungeonsguide.mod.gui.GuiDisplayer;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.online.update.VersionInfo;
import kr.syeyoung.dungeonsguide.mod.events.annotations.SubscribeEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RealtimeConnectedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RealtimeMessageEvent;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.GlobalHUDScale;
import kr.syeyoung.dungeonsguide.proto.ClientEvent;
import kr.syeyoung.dungeonsguide.proto.ConsentUpdate;
import kr.syeyoung.dungeonsguide.proto.Ping;
import kr.syeyoung.dungeonsguide.proto.ServerEvent;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.nio.ByteBuffer;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class RealtimeManager {
    private static final Logger logger = LogManager.getLogger("RealtimeManager");
    public static final String URL = "wss://api.dungeons.guide/v3/ws";

    // the server closes a socket that sent nothing for 90 s
    private static final long PING_INTERVAL_SECONDS = 30;
    private static final long INITIAL_RETRY_DELAY_SECONDS = 2;
    private static final long MAX_RETRY_DELAY_SECONDS = 64;
    private static final long STABLE_CONNECTION_MILLIS = 60_000;

    private static RealtimeManager INSTANCE;
    public static RealtimeManager getInstance() {
        if (INSTANCE == null) INSTANCE = new RealtimeManager();
        return INSTANCE;
    }

    private final ScheduledExecutorService executor = DungeonsGuide.getDungeonsGuide().registerExecutorService(Executors.newSingleThreadScheduledExecutor(new ThreadFactoryBuilder()
            .setThreadFactory(DungeonsGuide.THREAD_FACTORY)
            .setNameFormat("DG-Realtime-%d").build()));
    private final AtomicLong nextId = new AtomicLong();

    private volatile WebSocketClient connection;
    private ScheduledFuture<?> scheduledConnect;
    private long retryDelay = INITIAL_RETRY_DELAY_SECONDS;

    public boolean isConnected() {
        WebSocketClient current = connection;
        return current != null && current.isOpen();
    }

    public void send(ClientEvent.Builder event) {
        WebSocketClient current = connection;
        if (current == null || !current.isOpen()) throw new IllegalStateException("Realtime not connected");
        if (Sentry.isEnabled()) {
            SentryTraceHeader trace = Sentry.getTraceparent();
            if (trace != null) event.setTraceparent(new W3CTraceparentHeader(trace.getTraceId(), trace.getSpanId(), trace.isSampled()).getValue());
            BaggageHeader baggage = Sentry.getBaggage();
            if (baggage != null) event.setBaggage(baggage.getValue());
        }
        current.send(event.setId(Long.toString(nextId.incrementAndGet())).build().toByteArray());
    }

    @SubscribeEvent
    public void onAuthChanged(AuthChangedEvent event) {
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            retryDelay = INITIAL_RETRY_DELAY_SECONDS;
            connect();
        });
    }

    @SubscribeEvent
    public void onConsentChanged(ConsentChangedEvent event) {
        if (!isConnected()) return;
        send(ClientEvent.newBuilder().setConsent(ConsentUpdate.newBuilder().putAllAccepted(ConsentManager.getInstance().getAccepted())));
    }

    private void connect() {
        if (scheduledConnect != null) scheduledConnect.cancel(false);
        scheduledConnect = null;
        WebSocketClient previous = connection;
        connection = null;
        if (previous != null) previous.close();

        String token = AuthManager.getInstance().getWorkingTokenOrNull();
        if (token == null) return;

        WebSocketClient client = new WebSocketClient(URI.create(URL)) {
            private volatile long openedAt;

            @Override
            public void onOpen(ServerHandshake handshake) {
                if (connection != this) return;
                logger.info("Realtime connected");
                openedAt = System.currentTimeMillis();
                Minecraft.getInstance().execute(() -> DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new RealtimeConnectedEvent()));
            }

            @Override
            public void onMessage(String message) {
                logger.warn("Unexpected text frame on the realtime socket");
            }

            @Override
            public void onMessage(ByteBuffer bytes) {
                if (connection != this) return;
                ServerEvent event;
                try {
                    event = ServerEvent.parseFrom(bytes);
                } catch (InvalidProtocolBufferException e) {
                    logger.error("Unreadable realtime frame", e);
                    return;
                }
                if (event.hasAck() && !event.getAck().getOk())
                    logger.warn("Realtime request {} failed: {} {}", event.getAck().getId(), event.getAck().getError().getCode(), event.getAck().getError().getMessage());
                if (event.hasAck() && event.getAck().getError().getCode().equals("consent_required") && event.getAck().getError().getDocument().equals(ConsentManager.ONLINE))
                    Minecraft.getInstance().execute(() -> GuiDisplayer.INSTANCE.displayGui(new GuiScreenAdapter(new GlobalHUDScale(new WidgetConsentOnline()))));
                Minecraft.getInstance().execute(() -> DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new RealtimeMessageEvent(event)));
            }

            @Override
            public void onClose(int code, String reason, boolean remote) {
                logger.info("Realtime closed: {} {}", code, reason);
                if (executor.isShutdown()) return;
                executor.execute(() -> {
                    if (connection != this) return;
                    connection = null;
                    if (openedAt != 0 && System.currentTimeMillis() - openedAt >= STABLE_CONNECTION_MILLIS) retryDelay = INITIAL_RETRY_DELAY_SECONDS;
                    scheduleConnect();
                });
            }

            @Override
            public void onError(Exception e) {
                logger.error("Realtime error with message {}", String.valueOf(Throwables.getRootCause(e)));
            }
        };
        client.addHeader("Authorization", "Bearer " + token);
        client.addHeader("User-Agent", "DungeonsGuide/" + VersionInfo.VERSION);
        String consent = ConsentManager.getInstance().header();
        if (consent != null) client.addHeader("X-DG-Consent", consent);
        if (Sentry.isEnabled()) {
            SentryTraceHeader trace = Sentry.getTraceparent();
            W3CTraceparentHeader traceparent = trace == null ? null : new W3CTraceparentHeader(trace.getTraceId(), trace.getSpanId(), trace.isSampled());
            if (traceparent != null) client.addHeader(traceparent.getName(), traceparent.getValue());
            BaggageHeader baggage = Sentry.getBaggage();
            if (baggage != null) client.addHeader(baggage.getName(), baggage.getValue());
        }
        connection = client;
        client.connect();
    }

    private void scheduleConnect() {
        long delayMillis = retryDelay * 1000 + ThreadLocalRandom.current().nextLong(retryDelay * 1000);
        logger.info("Reconnecting realtime in {} ms", delayMillis);
        scheduledConnect = executor.schedule(this::connect, delayMillis, TimeUnit.MILLISECONDS);
        retryDelay = Math.min(retryDelay * 2, MAX_RETRY_DELAY_SECONDS);
    }

    public void cleanup() {
        executor.shutdownNow();
        WebSocketClient current = connection;
        connection = null;
        if (current != null) current.close();
    }

    public void init() {
        executor.scheduleAtFixedRate(() -> {
            if (!isConnected()) return;
            try {
                send(ClientEvent.newBuilder().setPing(Ping.getDefaultInstance()));
            } catch (RuntimeException e) {
                logger.warn("Realtime ping failed with message {}", String.valueOf(Throwables.getRootCause(e)));
            }
        }, PING_INTERVAL_SECONDS, PING_INTERVAL_SECONDS, TimeUnit.SECONDS);
        executor.execute(this::connect);
    }
}
