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

package kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.widget;

import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.FeatureViewPlayerStatsOnJoin;
import kr.syeyoung.dungeonsguide.mod.features.impl.party.playerpreview.datarenders.DataRendererRegistry;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.DomElement;
import kr.syeyoung.dungeonsguide.mod.gui.elements.Column;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.AbsLocationPopup;
import kr.syeyoung.dungeonsguide.mod.gui.elements.popups.PopupMgr;
import kr.syeyoung.dungeonsguide.mod.gui.primitive.Rect;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class WidgetDataRendererEditor extends AnnotatedImportOnlyWidget {
    @Bind(variableName = "current")
    public final BindableAttribute<Column> current = new BindableAttribute<>(Column.class);
    @Bind(variableName = "available")
    public final BindableAttribute<Column> available = new BindableAttribute<>(Column.class);
    @Bind(variableName = "currentArea")
    public final BindableAttribute<DomElement> currentArea = new BindableAttribute<>(DomElement.class);

    private final FeatureViewPlayerStatsOnJoin feature;
    private String dragged;
    private AbsLocationPopup dragPopup;
    private double dragOffsetX;
    private double dragOffsetY;
    private WidgetDataRendererEditorEntry placeholder;
    private int placeholderIndex = -1;

    public WidgetDataRendererEditor(FeatureViewPlayerStatsOnJoin feature) {
        super(Identifier.parse("dungeonsguide:gui/features/profile_viewer/datarenderer_editor.gui"));
        this.feature = feature;
    }

    private List<String> getDataRenderers() {
        return feature.<List<String>>getParameter("datarenderers").getValue();
    }

    @Override
    public void onMount() {
        super.onMount();
        refresh();
    }

    private void refresh() {
        current.getValue().removeAllWidget();
        List<String> dataRenderers = getDataRenderers();
        for (int i = 0; i <= dataRenderers.size(); i++) {
            if (i == placeholderIndex) current.getValue().addWidget(placeholder);
            if (i < dataRenderers.size()) current.getValue().addWidget(new WidgetDataRendererEditorEntry(dataRenderers.get(i), this, 0xFFAAAAAA));
        }

        Set<String> rest = new HashSet<>(DataRendererRegistry.getValidDataRenderer());
        rest.removeAll(getDataRenderers());
        rest.remove(dragged);
        available.getValue().removeAllWidget();
        for (String id : rest) {
            available.getValue().addWidget(new WidgetDataRendererEditorEntry(id, this, 0xFFAAAAAA));
        }
    }

    public void pickUp(WidgetDataRendererEditorEntry entry, int absMouseX, int absMouseY) {
        getDataRenderers().remove(entry.getId());
        getDomElement().obtainFocus();
        dragged = entry.getId();
        Rect bounds = entry.getDomElement().getAbsBounds();
        dragOffsetX = absMouseX - bounds.getX();
        dragOffsetY = absMouseY - bounds.getY();
        dragPopup = new AbsLocationPopup(absMouseX - dragOffsetX, absMouseY - dragOffsetY, new WidgetDataRendererEditorEntry(dragged, null, 0xFFAAAAAA), false);
        PopupMgr.getPopupMgr(getDomElement()).openPopup(dragPopup, a -> {});
        placeholder = new WidgetDataRendererEditorEntry(entry.getId(), null, 0xFF777777);
        placeholderIndex = -1;
        updatePlaceholder(absMouseX, absMouseY);
        refresh();
    }

    @Override
    public void mouseClickMove(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (dragged == null) return;
        dragPopup.absX.setValue(absMouseX - dragOffsetX);
        dragPopup.absY.setValue(absMouseY - dragOffsetY);
        if (updatePlaceholder(absMouseX, absMouseY)) refresh();
    }

    private boolean updatePlaceholder(int absMouseX, int absMouseY) {
        int index = -1;
        if (currentArea.getValue().getAbsBounds().contains(absMouseX, absMouseY)) {
            index = 0;
            for (DomElement child : current.getValue().getDomElement().getChildren()) {
                if (child == placeholder.getDomElement()) continue;
                Rect bounds = child.getAbsBounds();
                if (bounds != null && absMouseY < bounds.getY() + bounds.getHeight() / 2) break;
                index++;
            }
        }
        if (index == placeholderIndex) return false;
        placeholderIndex = index;
        return true;
    }

    @Override
    public void mouseReleased(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int state) {
        if (dragged == null) return;
        PopupMgr.getPopupMgr(getDomElement()).closePopup(dragPopup, null);
        if (placeholderIndex != -1) getDataRenderers().add(placeholderIndex, dragged);
        dragged = null;
        dragPopup = null;
        placeholder = null;
        placeholderIndex = -1;
        refresh();
    }
}
