package dev.guildcraft.client.ui;

import dev.guildcraft.client.GuildClientData;
import dev.guildcraft.guild.GuildAvatars;
import dev.guildcraft.guild.GuildColors;
import dev.guildcraft.guild.GuildRank;
import dev.guildcraft.network.GuildActionPayload;
import dev.guildcraft.network.GuildNetwork;
import dev.guildcraft.network.GuildSyncPayload.GuildView;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GuildSettingsScreen extends Screen {
    private static final int WIDTH = 380;
    private static final int HEIGHT = 232;

    private int panelX;
    private int panelY;
    private EditBox nameBox;
    private EditBox tagBox;
    private EditBox descriptionBox;
    private EditBox motdBox;
    private EditBox colorBox;
    private GuildButton openButton;
    private GuildButton ffButton;
    private GuildButton saveButton;
    private int selectedColor = GuildColors.DEFAULT_COLOR;
    private String selectedAvatar = GuildAvatars.DEFAULT_ID;
    private long openedAt = System.currentTimeMillis();
    private boolean openSoundPlayed;
    private boolean openValue;
    private boolean friendlyFireValue;
    @Nullable
    private Component localError;
    private final List<ColorSwatchButton> colorButtons = new ArrayList<>();
    private final List<EmblemButton> avatarButtons = new ArrayList<>();

    public GuildSettingsScreen() {
        super(Component.translatable("guildcraft.gui.settings.title"));
    }

    @Override
    protected void init() {
        GuildView guild = GuildClientData.guild();
        if (guild == null || guild.selfRank() != GuildRank.LEADER) {
            this.minecraft.setScreen(new GuildScreen());
            return;
        }

        this.panelX = (this.width - WIDTH) / 2;
        this.panelY = (this.height - HEIGHT) / 2;
        this.selectedColor = guild.color();
        this.selectedAvatar = guild.avatar();
        this.openValue = guild.open();
        this.friendlyFireValue = guild.friendlyFire();
        this.colorButtons.clear();
        this.avatarButtons.clear();

        this.addRenderableWidget(new GlyphButton(this.panelX + WIDTH - 21, this.panelY + 9, 12, 12, "X",
                button -> this.onClose(), GuildTheme.DANGER,
                Component.translatable("guildcraft.gui.close"), false));

        int left = this.panelX + 16;
        this.nameBox = new GuildTextField(this.font, left, this.panelY + 50, 230, 18,
                Component.translatable("guildcraft.gui.name"));
        this.nameBox.setMaxLength(10);
        this.nameBox.setValue(guild.name());
        this.addRenderableWidget(this.nameBox);

        this.tagBox = new GuildTextField(this.font, left + 240, this.panelY + 50, 108, 18,
                Component.translatable("guildcraft.gui.tag"));
        this.tagBox.setMaxLength(5);
        this.tagBox.setValue(guild.tag());
        this.addRenderableWidget(this.tagBox);

        this.descriptionBox = new GuildTextField(this.font, left, this.panelY + 80, WIDTH - 32, 18,
                Component.translatable("guildcraft.gui.description"));
        this.descriptionBox.setMaxLength(120);
        this.descriptionBox.setValue(guild.description());
        this.addRenderableWidget(this.descriptionBox);

        this.motdBox = new GuildTextField(this.font, left, this.panelY + 110, WIDTH - 32, 18,
                Component.translatable("guildcraft.gui.motd"));
        this.motdBox.setMaxLength(80);
        this.motdBox.setValue(guild.motd());
        this.motdBox.setHint(Component.translatable("guildcraft.gui.motd_hint"));
        this.addRenderableWidget(this.motdBox);

        this.colorBox = new GuildTextField(this.font, this.panelX + WIDTH - 100, this.panelY + 132, 84, 18,
                Component.translatable("guildcraft.gui.color"));
        this.colorBox.setMaxLength(7);
        this.colorBox.setValue(GuildColors.toHex(this.selectedColor));
        this.addRenderableWidget(this.colorBox);

        for (int i = 0; i < GuildColors.PALETTE.size(); i++) {
            int color = GuildColors.PALETTE.get(i);
            int x = left + i * 16;
            int y = this.panelY + 144;
            ColorSwatchButton swatch = new ColorSwatchButton(x, y, 12, color, button -> {
                this.selectedColor = color;
                if (this.colorBox != null) {
                    this.colorBox.setValue(GuildColors.toHex(color));
                }
                this.updateSwatches();
                this.updateAccent();
            });
            swatch.setSelected(color == this.selectedColor);
            this.colorButtons.add(swatch);
            this.addRenderableWidget(swatch);
        }

        for (int i = 0; i < GuildAvatars.all().size(); i++) {
            GuildAvatars.Emblem emblem = GuildAvatars.all().get(i);
            int x = left + i * 22;
            int y = this.panelY + 168;
            EmblemButton icon = new EmblemButton(x, y, 18, emblem, button -> {
                this.selectedAvatar = emblem.id();
                this.updateAvatars();
            });
            icon.setSelected(emblem.id().equals(this.selectedAvatar));
            this.avatarButtons.add(icon);
            this.addRenderableWidget(icon);
        }

        this.openButton = new GuildButton(left, this.panelY + 188, 150, 18,
                Component.empty(), button -> {
            this.openValue = !this.openValue;
            this.updateToggles();
        }, this.selectedColor, this.openValue);
        this.addRenderableWidget(this.openButton);

        this.ffButton = new GuildButton(left + 158, this.panelY + 188, 150, 18,
                Component.empty(), button -> {
            this.friendlyFireValue = !this.friendlyFireValue;
            this.updateToggles();
        }, this.selectedColor, this.friendlyFireValue);
        this.addRenderableWidget(this.ffButton);
        this.updateToggles();

        this.addRenderableWidget(new GuildButton(this.panelX + WIDTH - 196, this.panelY + 208, 80, 20,
                Component.translatable("guildcraft.gui.cancel"),
                button -> this.onClose(), GuildTheme.GOLD, false));
        this.saveButton = new GuildButton(this.panelX + WIDTH - 108, this.panelY + 208, 92, 20,
                Component.translatable("guildcraft.gui.save"), button -> this.save(),
                this.selectedColor, true);
        this.addRenderableWidget(this.saveButton);

        this.addRenderableWidget(new GuildButton(left, this.panelY + 208, 100, 20,
                Component.translatable("guildcraft.gui.disband"),
                button -> this.confirmDisband(), GuildTheme.DANGER, false, true));
        if (!this.openSoundPlayed) {
            this.openSoundPlayed = true;
            dev.guildcraft.client.GuildSounds.open();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void updateSwatches() {
        for (ColorSwatchButton swatch : this.colorButtons) {
            swatch.setSelected(swatch.color() == this.selectedColor);
        }
    }

    private void updateAvatars() {
        for (EmblemButton icon : this.avatarButtons) {
            icon.setSelected(icon.avatarId().equals(this.selectedAvatar));
        }
    }

    private void updateToggles() {
        if (this.openButton != null) {
            this.openButton.setMessage(Component.translatable("guildcraft.gui.setting.open",
                    Component.translatable(this.openValue ? "guildcraft.gui.on" : "guildcraft.gui.off")));
            this.openButton.setPrimary(this.openValue);
        }
        if (this.ffButton != null) {
            this.ffButton.setMessage(Component.translatable("guildcraft.gui.setting.ff",
                    Component.translatable(this.friendlyFireValue ? "guildcraft.gui.on" : "guildcraft.gui.off")));
            this.ffButton.setPrimary(this.friendlyFireValue);
        }
    }

    private void updateAccent() {
        if (this.saveButton != null) {
            this.saveButton.setAccent(this.selectedColor);
        }
        if (this.openButton != null) {
            this.openButton.setAccent(this.selectedColor);
        }
        if (this.ffButton != null) {
            this.ffButton.setAccent(this.selectedColor);
        }
    }

    private void save() {
        Integer parsed = parseColor(this.colorBox == null ? "" : this.colorBox.getValue());
        if (parsed == null) {
            this.localError = Component.translatable("guildcraft.error.color_invalid");
            return;
        }
        String name = this.nameBox == null ? "" : this.nameBox.getValue().trim();
        String tag = this.tagBox == null ? "" : this.tagBox.getValue().trim();
        if (!name.matches("[\\p{L}\\p{N} _'-]{3,24}")) {
            this.localError = Component.translatable("guildcraft.error.name_invalid", 3, 24);
            return;
        }
        if (!tag.matches("[A-Za-z0-9]{2,5}")) {
            this.localError = Component.translatable("guildcraft.error.tag_invalid", 2, 5);
            return;
        }
        this.localError = null;
        this.selectedColor = GuildColors.normalize(parsed);
        this.updateSwatches();
        this.updateAccent();
        GuildNetwork.sendToServer(GuildActionPayload.saveSettings(
                name,
                tag,
                this.descriptionBox == null ? "" : this.descriptionBox.getValue(),
                this.motdBox == null ? "" : this.motdBox.getValue(),
                parsed,
                this.selectedAvatar,
                this.openValue,
                this.friendlyFireValue));
    }

    private void confirmDisband() {
        this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                GuildNetwork.sendToServer(GuildActionPayload.simple(GuildActionPayload.Action.DISBAND));
            }
            this.minecraft.setScreen(this);
        }, Component.translatable("guildcraft.gui.confirm_disband_title"),
                Component.translatable("guildcraft.gui.confirm_disband")));
    }

    @Override
    public void onClose() {
        dev.guildcraft.client.GuildSounds.close();
        this.minecraft.setScreen(new GuildScreen());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return GuildAnimation.progress(this.openedAt) < 1.0F
                || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_S
                && (modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL) != 0) {
            this.save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        GuildTheme.backdrop(graphics, this.width, this.height, this.selectedColor, GuildAnimation.progress(this.openedAt));
        float animation = GuildAnimation.progress(this.openedAt);
        GuildAnimation.push(graphics, animation, this.width / 2, this.height / 2);
        GuildTheme.panel(graphics, this.panelX, this.panelY, WIDTH, HEIGHT, this.selectedColor);

        Component status = this.localError;
        if (status == null) {
            GuildClientData.Toast toast = GuildClientData.toast();
            if (toast != null) {
                status = toast.message();
            }
        }
        // A result or an error briefly takes the title's place, so the header stays one centred line.
        if (status != null) {
            GuildTheme.title(graphics, this.font,
                    Component.literal(this.font.plainSubstrByWidth(status.getString(), WIDTH - 60)),
                    this.panelX, this.panelY, WIDTH, this.localError != null ? GuildTheme.DANGER : GuildTheme.SUCCESS);
        } else {
            GuildTheme.title(graphics, this.font, this.title, this.panelX, this.panelY, WIDTH, GuildTheme.TEXT);
        }

        int left = this.panelX + 16;
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.name"),
                left, this.panelY + 42, GuildTheme.MUTED, false);
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.tag"),
                left + 240, this.panelY + 42, GuildTheme.MUTED, false);
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.description"),
                left, this.panelY + 72, GuildTheme.MUTED, false);
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.motd"),
                left, this.panelY + 102, GuildTheme.MUTED, false);

        graphics.drawString(this.font, Component.translatable("guildcraft.gui.color"),
                left, this.panelY + 132, GuildTheme.MUTED, false);
        Component colorLabel = Component.translatable("guildcraft.gui.color");
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.color_hint"),
                left + this.font.width(colorLabel) + 8, this.panelY + 132, GuildTheme.DIM, false);

        graphics.drawString(this.font, Component.translatable("guildcraft.gui.avatar"),
                left, this.panelY + 158, GuildTheme.MUTED, false);

        GuildAnimation.pop(graphics);
        if (animation < 1.0F) {
            return;
        }

        for (var renderable : this.renderables) {
            renderable.render(graphics, mouseX, mouseY, partialTick);
        }
        // The chosen colour, as a chip inside the hex field: the field and its result read as one control.
        int chipX = this.panelX + WIDTH - 100 + 84 - 15;
        int chipY = this.panelY + 136;
        GuildTheme.frame(graphics, chipX, chipY, 10, 10, 0xFF000000 | this.selectedColor, GuildTheme.BORDER_HOVER);

        for (EmblemButton icon : this.avatarButtons) {
            if (icon.isHovered()) {
                graphics.renderTooltip(this.font, icon.tooltip(), mouseX, mouseY);
                return;
            }
        }
    }

    private static Integer parseColor(String input) {
        String hex = input.startsWith("#") ? input.substring(1) : input;
        if (hex.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}

