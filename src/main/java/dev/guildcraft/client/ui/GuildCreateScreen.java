package dev.guildcraft.client.ui;

import dev.guildcraft.client.GuildClientData;
import dev.guildcraft.guild.GuildAvatars;
import dev.guildcraft.guild.GuildColors;
import dev.guildcraft.network.GuildActionPayload;
import dev.guildcraft.network.GuildNetwork;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GuildCreateScreen extends Screen {
    private static final int WIDTH = 340;
    private static final int HEIGHT = 232;

    private int panelX;
    private int panelY;
    private EditBox nameBox;
    private EditBox tagBox;
    private EditBox descriptionBox;
    private int selectedColor = GuildColors.DEFAULT_COLOR;
    private String selectedAvatar = GuildAvatars.DEFAULT_ID;
    @Nullable
    private Component localError;
    private GuildButton createButton;
    private long openedAt = System.currentTimeMillis();
    private boolean openSoundPlayed;
    private final List<ColorSwatchButton> colorButtons = new ArrayList<>();
    private final List<EmblemButton> avatarButtons = new ArrayList<>();

    public GuildCreateScreen() {
        super(Component.translatable("guildcraft.gui.create.title"));
    }

    @Override
    protected void init() {
        this.panelX = (this.width - WIDTH) / 2;
        this.panelY = (this.height - HEIGHT) / 2;
        this.colorButtons.clear();
        this.avatarButtons.clear();

        this.addRenderableWidget(new GlyphButton(this.panelX + WIDTH - 21, this.panelY + 9, 12, 12, "X",
                button -> this.onClose(), GuildTheme.DANGER,
                Component.translatable("guildcraft.gui.close"), false));

        int left = this.panelX + 16;
        this.nameBox = new GuildTextField(this.font, left, this.panelY + 50, 196, 18,
                Component.translatable("guildcraft.gui.name"));
        this.nameBox.setMaxLength(10);
        this.nameBox.setHint(Component.translatable("guildcraft.gui.name_hint"));
        this.nameBox.setFocused(true);
        this.addRenderableWidget(this.nameBox);

        this.tagBox = new GuildTextField(this.font, left + 206, this.panelY + 50, 102, 18,
                Component.translatable("guildcraft.gui.tag"));
        this.tagBox.setMaxLength(5);
        this.tagBox.setHint(Component.translatable("guildcraft.gui.tag_hint"));
        this.addRenderableWidget(this.tagBox);

        this.descriptionBox = new GuildTextField(this.font, left, this.panelY + 82, WIDTH - 32, 18,
                Component.translatable("guildcraft.gui.description"));
        this.descriptionBox.setMaxLength(120);
        this.descriptionBox.setHint(Component.translatable("guildcraft.gui.description_hint"));
        this.addRenderableWidget(this.descriptionBox);

        int swatchSize = 14;
        for (int i = 0; i < GuildColors.PALETTE.size(); i++) {
            int color = GuildColors.PALETTE.get(i);
            int x = left + (i % 8) * 18;
            int y = this.panelY + 116 + (i / 8) * 18;
            ColorSwatchButton swatch = new ColorSwatchButton(x, y, swatchSize, color, button -> {
                this.selectedColor = color;
                this.updateSwatches();
            });
            swatch.setSelected(color == this.selectedColor);
            this.colorButtons.add(swatch);
            this.addRenderableWidget(swatch);
        }

        int avatarSize = 18;
        for (int i = 0; i < GuildAvatars.all().size(); i++) {
            GuildAvatars.Emblem emblem = GuildAvatars.all().get(i);
            int x = left + i * 22;
            int y = this.panelY + 164;
            EmblemButton icon = new EmblemButton(x, y, avatarSize, emblem, button -> {
                this.selectedAvatar = emblem.id();
                this.updateAvatars();
            });
            icon.setSelected(emblem.id().equals(this.selectedAvatar));
            this.avatarButtons.add(icon);
            this.addRenderableWidget(icon);
        }

        this.addRenderableWidget(new GuildButton(this.panelX + WIDTH - 100, this.panelY + 204, 84, 20,
                Component.translatable("guildcraft.gui.cancel"),
                button -> this.onClose(), GuildTheme.GOLD, false));
        this.createButton = new GuildButton(this.panelX + WIDTH - 196, this.panelY + 204, 90, 20,
                Component.translatable("guildcraft.gui.create.submit"),
                button -> this.submit(), this.selectedColor, true, false);
        this.createButton.active = !GuildClientData.inGuild();
        this.addRenderableWidget(this.createButton);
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
        if (this.createButton != null) {
            this.createButton.setAccent(this.selectedColor);
        }
    }

    private void updateAvatars() {
        for (EmblemButton icon : this.avatarButtons) {
            icon.setSelected(icon.avatarId().equals(this.selectedAvatar));
        }
    }

    private void submit() {
        String name = this.nameBox == null ? "" : this.nameBox.getValue().trim();
        String tag = this.tagBox == null ? "" : this.tagBox.getValue().trim();
        String description = this.descriptionBox == null ? "" : this.descriptionBox.getValue().trim();

        if (!name.matches("[\\p{L}\\p{N} _'-]{3,24}")) {
            this.localError = Component.translatable("guildcraft.error.name_invalid", 3, 24);
            return;
        }
        if (!tag.matches("[A-Za-z0-9]{2,5}")) {
            this.localError = Component.translatable("guildcraft.error.tag_invalid", 2, 5);
            return;
        }
        if (description.length() > 120) {
            this.localError = Component.translatable("guildcraft.error.description_too_long", 120);
            return;
        }

        this.localError = null;
        GuildNetwork.sendToServer(GuildActionPayload.create(
                name, tag, description, this.selectedColor, this.selectedAvatar));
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        GuildTheme.backdrop(graphics, this.width, this.height, this.selectedColor, GuildAnimation.progress(this.openedAt));
        float animation = GuildAnimation.progress(this.openedAt);
        GuildAnimation.push(graphics, animation, this.width / 2, this.height / 2);
        GuildTheme.panel(graphics, this.panelX, this.panelY, WIDTH, HEIGHT, this.selectedColor);

        GuildTheme.title(graphics, this.font, this.title, this.panelX, this.panelY, WIDTH, GuildTheme.TEXT);

        int left = this.panelX + 16;
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.name"),
                left, this.panelY + 42, GuildTheme.MUTED, false);
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.tag"),
                left + 206, this.panelY + 42, GuildTheme.MUTED, false);
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.description"),
                left, this.panelY + 74, GuildTheme.MUTED, false);

        graphics.drawString(this.font, Component.translatable("guildcraft.gui.color"),
                left, this.panelY + 106, GuildTheme.MUTED, false);
        graphics.drawString(this.font, GuildColors.toHex(this.selectedColor),
                left + 46, this.panelY + 106, GuildTheme.accentText(this.selectedColor), false);

        graphics.drawString(this.font, Component.translatable("guildcraft.gui.avatar"),
                left, this.panelY + 154, GuildTheme.MUTED, false);
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.avatar_hint"),
                left + 72, this.panelY + 154, GuildTheme.DIM, false);

        GuildClientData.Toast toast = GuildClientData.toast();
        if (this.localError != null) {
            graphics.drawString(this.font, this.localError, left, this.panelY + 188,
                    GuildTheme.DANGER, false);
        } else if (GuildClientData.inGuild()) {
            graphics.drawString(this.font, Component.translatable("guildcraft.gui.already_in_guild"),
                    left, this.panelY + 188, GuildTheme.DANGER, false);
        } else if (toast != null) {
            graphics.drawString(this.font, toast.message(), left, this.panelY + 188,
                    toast.success() ? GuildTheme.SUCCESS : GuildTheme.DANGER, false);
        }

        GuildAnimation.pop(graphics);
        if (animation < 1.0F) {
            return;
        }

        for (var renderable : this.renderables) {
            renderable.render(graphics, mouseX, mouseY, partialTick);
        }

        for (EmblemButton icon : this.avatarButtons) {
            if (icon.isHovered()) {
                graphics.renderTooltip(this.font, icon.tooltip(), mouseX, mouseY);
                break;
            }
        }
    }
}

