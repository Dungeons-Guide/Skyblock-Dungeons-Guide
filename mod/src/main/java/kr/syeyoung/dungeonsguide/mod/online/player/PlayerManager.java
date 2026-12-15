package kr.syeyoung.dungeonsguide.mod.online.player;

import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;
import kr.syeyoung.dungeonsguide.mod.events.annotations.SubscribeEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.DGPlayerJoinEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.DGPlayerQuitEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RealtimeConnectedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RealtimeMessageEvent;
import kr.syeyoung.dungeonsguide.mod.online.realtime.RealtimeManager;
import kr.syeyoung.dungeonsguide.proto.ClientEvent;
import kr.syeyoung.dungeonsguide.proto.PlayerInfo;
import kr.syeyoung.dungeonsguide.proto.Watch;
import lombok.Getter;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PlayerManager {
    public static PlayerManager INSTANCE = new PlayerManager();
    // the server refuses a Watch of more than 500 players
    private static final int MAX_WATCHED = 500;

    private final Set<UUID> watched = new LinkedHashSet<>();

    @Getter
    private final Map<UUID, Boolean> onlineStatus = new HashMap<>();

    public void subscribeTo(UUID uuid) {
        if (!watched.add(uuid)) return;
        sendWatch();
    }

    public void subscribeTo(Collection<UUID> uuids) {
        if (!watched.addAll(uuids)) return;
        sendWatch();
    }

    public void unsubscribe(UUID uuid) {
        if (!watched.remove(uuid)) return;
        onlineStatus.remove(uuid);
        sendWatch();
    }

    private void sendWatch() {
        if (!RealtimeManager.getInstance().isConnected()) return;
        RealtimeManager.getInstance().send(ClientEvent.newBuilder().setWatch(Watch.newBuilder()
                .addAllPlayers(watched.stream().limit(MAX_WATCHED).map(UUID::toString).toList())));
    }

    @SubscribeEvent
    public void onRealtimeConnected(RealtimeConnectedEvent event) {
        sendWatch();
    }

    @SubscribeEvent
    public void onRealtimeMessage(RealtimeMessageEvent event) {
        if (!event.getMessage().hasPlayerInfo()) return;
        PlayerInfo info = event.getMessage().getPlayerInfo();
        if (!info.hasOnline()) return;
        UUID uuid = UUID.fromString(info.getPlayer());
        if (info.getOnline()) DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new DGPlayerJoinEvent(uuid));
        else DungeonsGuide.getDungeonsGuide().getEventBus().fireEvent(new DGPlayerQuitEvent(uuid));
    }

    @SubscribeEvent
    public void onOnline(DGPlayerJoinEvent event) {
        onlineStatus.put(event.getUuid(), true);
    }

    @SubscribeEvent
    public void onOffline(DGPlayerQuitEvent event) {
        onlineStatus.put(event.getUuid(), false);
    }
}
