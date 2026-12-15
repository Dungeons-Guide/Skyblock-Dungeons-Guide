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

package kr.syeyoung.dungeonsguide.mod.cosmetics;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import kr.syeyoung.dungeonsguide.mod.online.api.ApiClient;
import kr.syeyoung.dungeonsguide.mod.online.auth.AuthManager;
import kr.syeyoung.dungeonsguide.mod.online.privacy.ConsentManager;
import kr.syeyoung.dungeonsguide.mod.online.privacy.WidgetConsentOnline;
import kr.syeyoung.dungeonsguide.mod.gui.GuiDisplayer;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapter;
import kr.syeyoung.dungeonsguide.mod.gui.elements.GlobalHUDScale;
import kr.syeyoung.dungeonsguide.mod.events.impl.AuthChangedEvent;
import kr.syeyoung.dungeonsguide.mod.DungeonsGuide;

import kr.syeyoung.dungeonsguide.mod.cosmetics.chatdetectors.*;
import kr.syeyoung.dungeonsguide.mod.cosmetics.surgical.ReplacementContext;
import kr.syeyoung.dungeonsguide.mod.cosmetics.surgical.SurgicalReplacer;
import kr.syeyoung.dungeonsguide.mod.events.impl.TabListEntryEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.TabListNameFormatEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.RealtimeMessageEvent;
import kr.syeyoung.dungeonsguide.mod.features.FeatureRegistry;
import kr.syeyoung.dungeonsguide.mod.features.impl.etc.FeatureCollectDiagnostics;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.tab.TabList;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.tab.TabListEntry;
import kr.syeyoung.dungeonsguide.mod.online.player.PlayerManager;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import lombok.Getter;
import lombok.Setter;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import kr.syeyoung.dungeonsguide.mod.events.impl.ChatReceivedEvent;
import kr.syeyoung.dungeonsguide.mod.events.impl.PlayerNameFormatEvent;
import kr.syeyoung.dungeonsguide.mod.events.ListenerPriority;
import kr.syeyoung.dungeonsguide.mod.events.annotations.SubscribeEvent;
import org.json.JSONArray;
import org.json.JSONObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.client.Minecraft;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;

public class CosmeticsManager {
    private static final Logger logger = LogManager.getLogger("CosmeticsManager");
    @Getter
    private Map<UUID, CosmeticData> cosmeticDataMap = new ConcurrentHashMap<>();
    @Getter
    private Map<UUID, ActiveCosmetic> activeCosmeticMap = new ConcurrentHashMap<>();
    @Getter
    private Map<String, List<ActiveCosmetic>> activeCosmeticByType = new ConcurrentHashMap<>();
    @Getter
    private Map<UUID, List<ActiveCosmetic>> activeCosmeticByPlayer = new ConcurrentHashMap<>();
    @Getter
    private Map<String, List<ActiveCosmetic>> activeCosmeticByPlayerNameLowerCase = new ConcurrentHashMap<>();
    @Getter
    private Set<String> perms = new CopyOnWriteArraySet<>();


    private final Map<UUID, String> playerNames = new ConcurrentHashMap<>();
    private final ExecutorService executor = DungeonsGuide.getDungeonsGuide().registerExecutorService(Executors.newSingleThreadExecutor(new ThreadFactoryBuilder()
            .setThreadFactory(DungeonsGuide.THREAD_FACTORY)
            .setNameFormat("DG-Cosmetics-%d").build()));

    public void requestCosmetics() {
        String token = AuthManager.getInstance().getWorkingTokenOrNull();
        if (token == null) return;
        executor.execute(() -> {
            try {
                JSONObject mine = new JSONObject(ApiClient.get("/v3/cosmetics/me", token));
                Minecraft.getInstance().execute(() -> {
                    Set<String> owned = new HashSet<>();
                    for (Object o : mine.getJSONArray("owned")) {
                        JSONObject option = (JSONObject) o;
                        CosmeticData cosmeticData = toCosmeticData(option.getString("feature"), option.getJSONObject("cosmetic"), null);
                        cosmeticDataMap.put(cosmeticData.getId(), cosmeticData);
                        owned.add(cosmeticData.getReqPerm());
                    }
                    this.perms = new CopyOnWriteArraySet<>(owned);
                    applyWorn(Minecraft.getInstance().getUser().getProfileId(), mine.getJSONObject("worn"));
                });
            } catch (Exception e) {
                FeatureCollectDiagnostics.queueSendLogAsync(e);
                logger.error("Failed to fetch cosmetics", e);
            }
        });
    }

    public void setCosmetic(CosmeticData cosmetic) {
        if (!perms.contains(cosmetic.getReqPerm())) return;
        String token = AuthManager.getInstance().getWorkingTokenOrNull();
        if (token == null) return;
        executor.execute(() -> {
            try {
                HttpURLConnection connection = ApiClient.open("/v3/cosmetics/me/" + ApiClient.encode(cosmetic.getCosmeticType()), token);
                connection.setRequestMethod("PUT");
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setDoOutput(true);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(new JSONObject().put("feature", cosmetic.getReqPerm()).toString().getBytes(StandardCharsets.UTF_8));
                }
                onWornResponse(ApiClient.read(connection));
            } catch (Exception e) {
                FeatureCollectDiagnostics.queueSendLogAsync(e);
                logger.error("Failed to wear {}", cosmetic.getReqPerm(), e);
            }
        });
    }

    public void removeCosmetic(ActiveCosmetic activeCosmetic) {
        CosmeticData cosmeticData = cosmeticDataMap.get(activeCosmetic.getCosmeticData());
        if (cosmeticData == null) return;
        String token = AuthManager.getInstance().getWorkingTokenOrNull();
        if (token == null) return;
        executor.execute(() -> {
            try {
                HttpURLConnection connection = ApiClient.open("/v3/cosmetics/me/" + ApiClient.encode(cosmeticData.getCosmeticType()), token);
                connection.setRequestMethod("DELETE");
                onWornResponse(ApiClient.read(connection));
            } catch (Exception e) {
                FeatureCollectDiagnostics.queueSendLogAsync(e);
                logger.error("Failed to take off {}", cosmeticData.getReqPerm(), e);
            }
        });
    }

    private void onWornResponse(ApiClient.Response response) {
        if (response.code() >= 400) {
            logger.error("Cosmetics request failed: HTTP {} {}", response.code(), response.body());
            JSONObject error = new JSONObject(response.body());
            if (error.optString("error").equals("consent_required") && error.optString("document").equals(ConsentManager.ONLINE))
                Minecraft.getInstance().execute(() -> GuiDisplayer.INSTANCE.displayGui(new GuiScreenAdapter(new GlobalHUDScale(new WidgetConsentOnline()))));
            return;
        }
        JSONObject worn = new JSONObject(response.body());
        Minecraft.getInstance().execute(() -> applyWorn(Minecraft.getInstance().getUser().getProfileId(), worn));
    }

    private static CosmeticData toCosmeticData(String feature, JSONObject cosmetic, Object input) {
        CosmeticData cosmeticData = new CosmeticData();
        cosmeticData.setId(UUID.nameUUIDFromBytes(feature.getBytes(StandardCharsets.UTF_8)));
        cosmeticData.setCosmeticType(cosmetic.getString("slot"));
        cosmeticData.setReqPerm(feature);
        cosmeticData.setData(input instanceof String text ? text : cosmetic.optString("style", ""));
        return cosmeticData;
    }

    private void applyWorn(UUID player, JSONObject worn) {
        activeCosmeticMap.values().removeIf(activeCosmetic -> activeCosmetic.getPlayerUID().equals(player));
        String username = player.equals(Minecraft.getInstance().getUser().getProfileId()) ? Minecraft.getInstance().getUser().getName() : playerNames.get(player);
        for (String slot : worn.keySet()) {
            JSONObject selection = worn.getJSONObject(slot);
            CosmeticData cosmeticData = toCosmeticData(selection.getString("feature"), selection.getJSONObject("cosmetic"), selection.opt("input"));
            if (selection.has("input")) cosmeticData.setId(UUID.nameUUIDFromBytes((player + ":" + slot).getBytes(StandardCharsets.UTF_8)));
            cosmeticDataMap.putIfAbsent(cosmeticData.getId(), cosmeticData);
            if (username == null) continue;

            ActiveCosmetic activeCosmetic = new ActiveCosmetic();
            activeCosmetic.setActivityUID(UUID.nameUUIDFromBytes((player + ":" + slot).getBytes(StandardCharsets.UTF_8)));
            activeCosmetic.setPlayerUID(player);
            activeCosmetic.setCosmeticData(cosmeticData.getId());
            activeCosmetic.setUsername(username);
            activeCosmeticMap.put(activeCosmetic.getActivityUID(), activeCosmetic);
        }
        rebuildCaches();
    }

    private void rebuildCaches() {
        activeCosmeticByType = new HashMap<>();
        activeCosmeticByPlayer = new HashMap<>();
        Map<String, List<ActiveCosmetic>> activeCosmeticByPlayerName = new HashMap<>();
        for (ActiveCosmetic value : activeCosmeticMap.values()) {
            CosmeticData cosmeticData = cosmeticDataMap.get(value.getCosmeticData());
            if (cosmeticData != null) {
                List<ActiveCosmetic> cosmeticsByTypeList = activeCosmeticByType.computeIfAbsent(cosmeticData.getCosmeticType(), a-> new CopyOnWriteArrayList<>());
                cosmeticsByTypeList.add(value);
            }
            List<ActiveCosmetic> activeCosmetics = activeCosmeticByPlayer.computeIfAbsent(value.getPlayerUID(), a-> new CopyOnWriteArrayList<>());
            activeCosmetics.add(value);
            activeCosmetics = activeCosmeticByPlayerName.computeIfAbsent(value.getUsername().toLowerCase(), a-> new CopyOnWriteArrayList<>());
            activeCosmetics.add(value);
        }

        this.activeCosmeticByPlayerNameLowerCase = activeCosmeticByPlayerName;
    }

    @SubscribeEvent
    public void onAuthChanged(AuthChangedEvent event) {
        requestCosmetics();
    }

    @SubscribeEvent
    public void onRealtimeMessage(RealtimeMessageEvent event) {
        if (!event.getMessage().hasPlayerInfo() || !event.getMessage().getPlayerInfo().hasCosmetics()) return;
        kr.syeyoung.dungeonsguide.proto.PlayerInfo info = event.getMessage().getPlayerInfo();
        applyWorn(UUID.fromString(info.getPlayer()), info.getCosmetics().isEmpty() ? new JSONObject() : new JSONObject(info.getCosmetics()));
    }

    @Getter @Setter
    private static List<IChatDetector> iChatDetectors = new ArrayList<>();
    static {
        iChatDetectors.add(new ChatDetectorProbablyUniversal());
        iChatDetectors.add(new ChatDetectorFriendList());
        iChatDetectors.add(new ChatDetectorGuildPartyList());
        iChatDetectors.add(new ChatDetectorPartyMessages());
        iChatDetectors.add(new ChatDetectorJoinLeave());
    }

    private final ThreadLocal<Stack<List<ReplacementContext>>> contextThreadLocal = new ThreadLocal<>();
    @SubscribeEvent(priority = ListenerPriority.FIRST, receiveCanceled = true)
    public void onChatDetect(ChatReceivedEvent clientChatReceivedEvent) {
        try {
            if (clientChatReceivedEvent.type == 2) return;
            List<ReplacementContext> total = new ArrayList<>();
            for (IChatDetector iChatReplacer : iChatDetectors) {
                List<ReplacementContext> replacementContext = iChatReplacer.getReplacementContext(clientChatReceivedEvent.message);
                if (replacementContext != null) {
                    total.addAll(replacementContext);
                }
            }
            if (contextThreadLocal.get() == null)
                contextThreadLocal.set(new Stack<>());
            contextThreadLocal.get().push(total);
        } catch (Exception t) {
            System.out.println(clientChatReceivedEvent.message);
            FeatureCollectDiagnostics.queueSendLogAsync(t);
            t.printStackTrace();
        }
    }

    @SubscribeEvent(priority = ListenerPriority.LAST, receiveCanceled = true)
    public void onChat(ChatReceivedEvent clientChatReceivedEvent) {
        try {
            Stack<List<ReplacementContext>> threadCtx = contextThreadLocal.get();
            if (threadCtx == null) return;
            if (clientChatReceivedEvent.type == 2) return;
            if (clientChatReceivedEvent.isCanceled()) {
                threadCtx.pop();
                return;
            }

            List<ReplacementContext> replacementContexts = threadCtx.pop();

            LinkedList<Component> chatComponents = SurgicalReplacer.linearifyMoveColorCharToStyle(clientChatReceivedEvent.message);
            for (ReplacementContext replacementContext : replacementContexts) {
                if (replacementContext.getUsername().isEmpty()) continue;
                List<ActiveCosmetic> activeCosmetics = getActiveCosmeticByPlayerNameLowerCase()
                        .get(replacementContext.getUsername().toLowerCase());
                String color=null, rawPrefix=null, rawPrefixColor=null;
                if (activeCosmetics != null) {
                    for (ActiveCosmetic activeCosmetic : activeCosmetics) {
                        CosmeticData cosmeticData = getCosmeticDataMap().get(activeCosmetic.getCosmeticData());
                        if (cosmeticData != null && cosmeticData.getCosmeticType().equals("ncolor")) {
                            color = cosmeticData.getData().replace("&", "§");
                        } else if (cosmeticData != null && cosmeticData.getCosmeticType().equals("nprefix")) {
                            rawPrefix = cosmeticData.getData().replace("&", "§");
                        } else if (cosmeticData != null && cosmeticData.getCosmeticType().equals("bracket_color")) {
                            rawPrefixColor = cosmeticData.getData().replace("&", "§");
                        }
                    }
                }

                if (color == null && rawPrefix == null) continue;

                String prefix = null;
                if (rawPrefix != null) {
                    prefix = rawPrefix.substring(1);
                    char control = rawPrefix.charAt(0);
                    if (control != 'T' && control != 'Y') {
                        if (rawPrefixColor != null)
                            prefix = rawPrefixColor+"["+prefix+"§r"+rawPrefixColor+"]";
                    }
                }


                StringBuilder sb = new StringBuilder();
                for (Component chatComponent : chatComponents) {
                    String str = chatComponent.getString();
                    sb.append(str);
                }

                List<Integer> allIdxes = new ArrayList<>();
                int lastIdx = -1;
                String theThing = sb.toString();
                do {
                    lastIdx = theThing.indexOf(replacementContext.getUsername(), lastIdx+1);
                    if (lastIdx != -1)
                        allIdxes.add(lastIdx);
                } while (lastIdx != -1);

                int idx = allIdxes.stream()
                        .min(Comparator.comparingInt(a -> Math.abs(a - replacementContext.getNearIdx()))).orElse(-1);

                if (idx == -1) {
                    List<Component> components = SurgicalReplacer.inject(chatComponents,
                            SurgicalReplacer.linearifyMoveColorCharToStyle(
                                    Component.literal(prefix+" ")
                                            .setStyle(SurgicalReplacer.getChatStyleAt(chatComponents, 0))
                            ),
                            0, 0);
                    clientChatReceivedEvent.message = SurgicalReplacer.combine(components);
                    // since we couldn't find username anywhere, just do this.
                    return;
                }

                int stIdx = theThing.lastIndexOf('\n', idx) + 1;
                String beforeUsername = theThing.substring(theThing.lastIndexOf('\n', idx) + 1, idx);
                int startingSearch = beforeUsername.length();
                while (true) {
                    startingSearch = beforeUsername.lastIndexOf(' ', startingSearch-1);
                    if (startingSearch == -1) break;
                    if (startingSearch-1 >= 0) {
                        char c = beforeUsername.charAt(startingSearch-1);
                        int next = beforeUsername.lastIndexOf(' ', startingSearch-1);
                        if (c == ']' && beforeUsername.charAt(next+1) == '[') continue;
                        startingSearch ++;
                        break;
                    }
                }

                if (startingSearch == -1) startingSearch = 0;
                startingSearch += stIdx;

                if (color != null)
                    chatComponents = SurgicalReplacer.inject(chatComponents,
                            SurgicalReplacer.linearifyMoveColorCharToStyle(
                                    Component.literal(color+replacementContext.getUsername())
                                            .setStyle(SurgicalReplacer.getChatStyleAt(chatComponents, idx))
                            ),
                            idx, replacementContext.getUsername().length());

                if (prefix != null)
                    chatComponents = SurgicalReplacer.inject(chatComponents,
                            SurgicalReplacer.linearifyMoveColorCharToStyle(
                                    Component.literal(prefix+" ")
                                            .setStyle(SurgicalReplacer.getChatStyleAt(chatComponents, 0))
                            ),
                            startingSearch, 0);
            }
            clientChatReceivedEvent.message = SurgicalReplacer.combine(chatComponents);
        } catch (Exception t) {
            FeatureCollectDiagnostics.queueSendLogAsync(t);
            System.out.println(clientChatReceivedEvent.message);
            t.printStackTrace();
        }
    }


    @SubscribeEvent
    public void onTabListAdd(TabListEntryEvent.Add event) {
        List<UUID> watchTarget = new ArrayList<>();
        for (PlayerInfo playerInfo : event.getPlayerInfos()) {
            GameProfile profile = playerInfo.getProfile();
            if (profile.id().version() != 4 || profile.name() == null) continue;
            playerNames.put(profile.id(), profile.name());
            watchTarget.add(profile.id());
        }
        if (watchTarget.isEmpty()) return;
        PlayerManager.INSTANCE.subscribeTo(watchTarget);
    }

    @SubscribeEvent
    public void onTabListRemove(TabListEntryEvent.Remove event) {
        GameProfile profile = event.getPlayerInfo().getProfile();
        if (profile.id().version() == 4) {
            PlayerManager.INSTANCE.unsubscribe(profile.id());
        }
    }

    @SubscribeEvent
    public void onTabListNameFormat(TabListNameFormatEvent event) {
        TabListEntry entry = TabList.INSTANCE.getEntry(event.playerInfo.getProfile().id());
        String serverName = entry == null || entry.getDisplayName() == null ? event.playerInfo.getProfile().name() : TextUtils.getVisibleText(entry.getDisplayName());

        String actualName = null;
        UUID uuid = null;
        List<ActiveCosmetic> activeCosmetics;
        for (String s : serverName.split(" ")) {
            uuid = TabList.INSTANCE.getPlayer(s);
            if (uuid == null) continue;
            actualName = s;
            break;
        }

        if (actualName == null) return;

        boolean dg = FeatureRegistry.DG_INDICATOR.isEnabled() && PlayerManager.INSTANCE.getOnlineStatus().getOrDefault(uuid, false);


        if (dg) event.displayName = Component.literal("\ued00").append(event.displayName);

        activeCosmetics = getActiveCosmeticByPlayerNameLowerCase().get(actualName.toLowerCase());
        if (activeCosmetics == null) return;

        CosmeticData color=null;
        for (ActiveCosmetic activeCosmetic : activeCosmetics) {
            CosmeticData cosmeticData = getCosmeticDataMap().get(activeCosmetic.getCosmeticData());
            if (cosmeticData == null) continue;
            if (cosmeticData.getCosmeticType().equals("ncolor")) color = cosmeticData;
        }
        if (color == null) return;

        LinkedList<Component> components = SurgicalReplacer.linearifyMoveColorCharToStyle(event.displayName);
        StringBuilder sb = new StringBuilder();
        for (Component component : components) sb.append(component.getString());
        int idx = sb.indexOf(actualName);
        if (idx == -1) return;

        components = SurgicalReplacer.inject(components,
                SurgicalReplacer.linearifyMoveColorCharToStyle(
                        Component.literal(color.getData() + actualName)
                                .setStyle(SurgicalReplacer.getChatStyleAt(components, idx))
                ),
                idx, actualName.length());
        event.displayName = SurgicalReplacer.combine(components);
    }


    @SubscribeEvent(priority = ListenerPriority.LAST)
    public void nameFormat(PlayerNameFormatEvent nameFormat) {
        List<ActiveCosmetic> activeCosmetics = activeCosmeticByPlayer.get(nameFormat.entityPlayer.getGameProfile().id());
        boolean dg =
                FeatureRegistry.DG_INDICATOR.isEnabled() &&
                PlayerManager.INSTANCE.getOnlineStatus().getOrDefault(nameFormat.entityPlayer.getGameProfile().id(), false);

        String formatted = "";
        if (dg) {
            formatted += "\ued01";
        }


        if (activeCosmetics == null) {
            nameFormat.prefixes.add(Component.literal(formatted));
            return;
        }
        String color=null, rawPrefix=null, rawPrefixColor=null;
            for (ActiveCosmetic activeCosmetic : activeCosmetics) {
                CosmeticData cosmeticData = getCosmeticDataMap().get(activeCosmetic.getCosmeticData());
                if (cosmeticData != null && cosmeticData.getCosmeticType().equals("ncolor")) {
                    color = cosmeticData.getData().replace("&", "§");
                } else if (cosmeticData != null && cosmeticData.getCosmeticType().equals("nprefix")) {
                    rawPrefix = cosmeticData.getData().replace("&", "§");
                } else if (cosmeticData != null && cosmeticData.getCosmeticType().equals("bracket_color")) {
                    rawPrefixColor = cosmeticData.getData().replace("&", "§");
                }
            }

        String prefix = null;
        if (rawPrefix != null) {
            prefix = rawPrefix.substring(1);
            char control = rawPrefix.charAt(0);
            if (control != 'T' && control != 'Y') {
                if (rawPrefixColor != null)
                    prefix = rawPrefixColor+"["+prefix+"§r"+rawPrefixColor+"]";
            }
        }

        if (color != null)
            nameFormat.displayname = Component.literal(color+nameFormat.username);

        formatted += prefix+ " ";
        nameFormat.prefixes.add(Component.literal(formatted));
    }
}
