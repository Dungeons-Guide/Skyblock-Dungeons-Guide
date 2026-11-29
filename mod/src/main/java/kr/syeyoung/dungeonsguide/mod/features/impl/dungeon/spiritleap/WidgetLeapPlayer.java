package kr.syeyoung.dungeonsguide.mod.features.impl.dungeon.spiritleap;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import kr.syeyoung.dungeonsguide.mod.gui.BindableAttribute;
import kr.syeyoung.dungeonsguide.mod.gui.GuiScreenAdapterChestOverride;
import kr.syeyoung.dungeonsguide.mod.gui.xml.AnnotatedImportOnlyWidget;
import kr.syeyoung.dungeonsguide.mod.gui.xml.annotations.Bind;
import kr.syeyoung.dungeonsguide.mod.parallelUniverse.tab.TabListEntry;
import kr.syeyoung.dungeonsguide.mod.utils.string.TextUtils;
import kr.syeyoung.dungeonsguide.mod.utils.cursor.EnumCursor;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public class WidgetLeapPlayer extends AnnotatedImportOnlyWidget {

    @Bind(variableName = "name")
    public final BindableAttribute<String> playerName = new BindableAttribute<>(String.class);
    @Bind(variableName = "texture")
    public final BindableAttribute<String> texture = new BindableAttribute<>(String.class);

    @Bind(variableName = "backgroundColor")
    public final BindableAttribute<Integer> backgroundColor = new BindableAttribute<>(Integer.class);
    @Bind(variableName = "borderColor")
    public final BindableAttribute<Integer> borderColor = new BindableAttribute<>(Integer.class);

    private WarpTarget warpTarget;
    private String clazz;

    public WidgetLeapPlayer(WarpTarget target, TabListEntry entry) {
        super(Identifier.parse("dungeonsguide:gui/features/spiritleap/leapplayer.gui"));
        this.backgroundColor.setValue(0xFF555555);
        this.borderColor.setValue(0xFFFFFFFF);

        Component hoverName = target.getItemStack().getHoverName();
        TextColor color = hoverName.getStyle().getColor();
        ChatFormatting formatting = color == null ? null : ChatFormatting.getByName(color.serialize());
        String itemName = (formatting == null ? "" : formatting.toString()) + TextUtils.getVisibleText(hoverName);
        this.playerName.setValue(itemName);
        this.texture.setValue(entry != null ? entry.getLocationSkin().toString() : "dungeonsguide:map/maptexture.png");
        this.warpTarget = target;

        if (entry == null) {
            this.clazz = "";
        } else {
            String name = TextUtils.getVisibleText(entry.getEffectiveName());
            this.clazz = name.substring(name.indexOf("(") + 1);
        }
        // based on Adaptive
        if (clazz.startsWith("Archer")) {
            this.borderColor.setValue(0xFF5cae76); // green
            this.playerName.setValue("§c[A] §r"+itemName);
        } else if (clazz.startsWith("Berserk")) {
            this.borderColor.setValue(0xFFdb4d46); // red
            this.playerName.setValue("§c[B] §r"+itemName);
        } else if (clazz.startsWith("Mage")) {
            this.borderColor.setValue(0xFFba75e6); // purple
            this.playerName.setValue("§c[M] §r"+itemName);
        } else if (clazz.startsWith("Healer")) {
            this.borderColor.setValue(0xFFe4b64e); // yellow
            this.playerName.setValue("§c[H] §r"+itemName);
        } else if (clazz.startsWith("Tank")) {
            this.borderColor.setValue(0xFF8fd1c9); // blue
            this.playerName.setValue("§c[T] §r"+itemName);
        } else if (clazz.startsWith("DEAD")) {
            this.borderColor.setValue(0xFF333333); // black
            this.playerName.setValue("§c[Dead] §r"+itemName);
        }
    }

    @Override
    public boolean mouseMoved(int absMouseX, int absMouseY, double relMouseX0, double relMouseY0, boolean childHandled) {
        if (clazz.startsWith("DEAD")) return false;

        getDomElement().setCursor(EnumCursor.POINTING_HAND);

        this.backgroundColor.setValue(0xFF777777);

        return true;
    }

    @Override
    public void mouseExited(int absMouseX, int absMouseY, double relMouseX, double relMouseY) {
        if (clazz.startsWith("DEAD")) return;
        this.backgroundColor.setValue(0xFF555555);
    }

    @Override
    public boolean mouseClicked(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int mouseButton, boolean childHandled) {
        if (clazz.startsWith("DEAD")) return false;
        getDomElement().obtainFocus();

        this.backgroundColor.setValue(0xFF888888);

        return true;
    }

    @Override
    public void mouseReleased(int absMouseX, int absMouseY, double relMouseX, double relMouseY, int state) {
        if (clazz.startsWith("DEAD")) return;
        if (getDomElement().getAbsBounds().contains(absMouseX, absMouseY) && getDomElement().isFocused()) {
            this.backgroundColor.setValue(0xFF777777);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            GuiScreenAdapterChestOverride.getAdapter(getDomElement()).emulateClick(this.warpTarget.getSlotId(), 0, 0);
        } else {
            this.backgroundColor.setValue(0xFF555555);
        }
    }
}
