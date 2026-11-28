package dev.guildcraft.client.ui;

import dev.guildcraft.client.GuildClientData;
import dev.guildcraft.guild.GuildColors;
import dev.guildcraft.guild.GuildRank;
import dev.guildcraft.network.GuildActionPayload;
import dev.guildcraft.network.GuildNetwork;
import dev.guildcraft.network.GuildSyncPayload;
import dev.guildcraft.network.GuildSyncPayload.GuildSummary;
import dev.guildcraft.network.GuildSyncPayload.GuildView;
import dev.guildcraft.network.GuildSyncPayload.InviteView;
import dev.guildcraft.network.GuildSyncPayload.MemberView;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

public class GuildScreen extends Screen {
    private enum Page {
        OVERVIEW,
        MEMBERS,
        BROWSE
    }

    private static final int CONTENT_WIDTH = 266;
    private static final int MEMBERS_PER_PAGE = 5;
    private static final int GUILDS_PER_PAGE = 5;

    private Page page = Page.OVERVIEW;
    private int memberPage;
    private int browsePage;
    private int panelX;
    private int panelY;
    private int contentX;
    private int contentY;
    private long dataVersion = -1L;
    private long openedAt = System.currentTimeMillis();
    private boolean openSoundPlayed;
    private String inviteDraft = "";
    @Nullable
    private EditBox inviteBox;


    public GuildScreen() {
        super(Component.translatable("guildcraft.gui.title"));
    }

    @Override
    protected void init() {
        this.panelX = (this.width - GuildTheme.WIDTH) / 2;
        this.panelY = (this.height - GuildTheme.HEIGHT) / 2;
        this.contentX = this.panelX + 142;
        this.contentY = this.panelY + 64;
        this.refreshWidgets();
        this.dataVersion = GuildClientData.version();
        if (!this.openSoundPlayed) {
            this.openSoundPlayed = true;
            dev.guildcraft.client.GuildSounds.open();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return GuildAnimation.progress(this.openedAt) < 1.0F
                || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        dev.guildcraft.client.GuildSounds.close();
        super.onClose();
    }

    public void onDataChanged() {
        if (GuildClientData.guild() == null && this.page == Page.MEMBERS) {
            this.page = Page.OVERVIEW;
        }
        this.dataVersion = GuildClientData.version();
        this.refreshWidgets();
    }

    private void refreshWidgets() {
        if (this.inviteBox != null) {
            this.inviteDraft = this.inviteBox.getValue();
            this.inviteBox = null;
        }
        this.clearWidgets();

        GuildView guild = GuildClientData.guild();
        int accent = guild == null ? GuildTheme.ACCENT : guild.color();

        this.addRenderableWidget(new GlyphButton(
                this.panelX + GuildTheme.WIDTH - 21, this.panelY + 9, 12, 12, "X",
                button -> this.onClose(), GuildTheme.DANGER,
                Component.translatable("guildcraft.gui.close"), false));

        if (!GuildClientData.hasSynced()) {
            return;
        }

        if (guild == null) {
            if (this.page == Page.BROWSE) {
                this.addBrowseWidgets(null, accent);
            } else {
                this.addWelcomeWidgets(accent);
            }
            return;
        }

        this.addTabs(accent);
        switch (this.page) {
            case MEMBERS -> this.addMemberWidgets(guild, accent);
            case BROWSE -> this.addBrowseWidgets(guild, accent);
            default -> this.addOverviewWidgets(guild, accent);
        }
    }

    private void addTabs(int accent) {
        int y = this.panelY + 40;
        this.addRenderableWidget(new GuildButton(this.contentX, y, 86, 16,
                Component.translatable("guildcraft.gui.tab.overview"),
                button -> this.setPage(Page.OVERVIEW), accent, this.page == Page.OVERVIEW));
        this.addRenderableWidget(new GuildButton(this.contentX + 88, y, 86, 16,
                Component.translatable("guildcraft.gui.tab.members"),
                button -> this.setPage(Page.MEMBERS), accent, this.page == Page.MEMBERS));
        this.addRenderableWidget(new GuildButton(this.contentX + 176, y, 86, 16,
                Component.translatable("guildcraft.gui.tab.browse"),
                button -> this.setPage(Page.BROWSE), accent, this.page == Page.BROWSE));
    }

    private void setPage(Page page) {
        this.page = page;
        this.refreshWidgets();
    }

    private void addWelcomeWidgets(int accent) {
        int buttonY = this.contentY + 64;
        this.addRenderableWidget(new GuildButton(this.contentX, buttonY, 126, 20,
                Component.translatable("guildcraft.gui.create"), button ->
                this.minecraft.setScreen(new GuildCreateScreen()), accent, true));
        this.addRenderableWidget(new GuildButton(this.contentX + 140, buttonY, 126, 20,
                Component.translatable("guildcraft.gui.browse"), button ->
                this.setPage(Page.BROWSE), accent, false));

        List<InviteView> invites = GuildClientData.invites();
        int rowY = this.contentY + 96;
        int shown = Math.min(3, invites.size());
        for (int i = 0; i < shown; i++) {
            InviteView invite = invites.get(i);
            int y = rowY + i * 17;
            this.addRenderableWidget(new GlyphButton(this.contentX + CONTENT_WIDTH - 46, y + 1, 18, 12,
                    "OK", button -> GuildNetwork.sendToServer(GuildActionPayload.target(
                    GuildActionPayload.Action.ACCEPT_INVITE, invite.guildId())),
                    GuildTheme.SUCCESS, Component.translatable("guildcraft.gui.accept")));
            this.addRenderableWidget(new GlyphButton(this.contentX + CONTENT_WIDTH - 24, y + 1, 18, 12,
                    "X", button -> GuildNetwork.sendToServer(GuildActionPayload.target(
                    GuildActionPayload.Action.DECLINE_INVITE, invite.guildId())),
                    GuildTheme.DANGER, Component.translatable("guildcraft.gui.decline"), true));
        }
    }

    private void addOverviewWidgets(GuildView guild, int accent) {
        int right = this.contentX + CONTENT_WIDTH;

        if (guild.selfRank() == GuildRank.LEADER) {
            // Bottom-left corner of the window, in the footer row.
            this.addRenderableWidget(new GuildButton(this.panelX + 10, this.panelY + 217, 70, 12,
                    Component.translatable("guildcraft.gui.settings"),
                    button -> this.minecraft.setScreen(new GuildSettingsScreen()),
                    accent, false));
        } else {
            this.addRenderableWidget(new GuildButton(right - 56, this.contentY + 134, 56, 14,
                    Component.translatable("guildcraft.gui.leave"),
                    button -> this.confirmLeave(guild), GuildTheme.DANGER, false, true));
        }

        if (guild.selfRank().atLeast(GuildRank.OFFICER)) {
            this.inviteBox = new GuildTextField(this.font, this.contentX, this.contentY + 112, 174, 16,
                    Component.translatable("guildcraft.gui.invite_hint"));
            this.inviteBox.setMaxLength(16);
            this.inviteBox.setHint(Component.translatable("guildcraft.gui.invite_hint"));
            this.inviteBox.setValue(this.inviteDraft);
            this.addRenderableWidget(this.inviteBox);
            this.addRenderableWidget(new GuildButton(this.contentX + 180, this.contentY + 112, 86, 16,
                    Component.translatable("guildcraft.gui.invite"),
                    button -> {
                        if (this.inviteBox != null && !this.inviteBox.getValue().isBlank()) {
                            GuildNetwork.sendToServer(GuildActionPayload.invite(this.inviteBox.getValue().trim()));
                            this.inviteDraft = "";
                            this.inviteBox.setValue("");
                        }
                    }, accent, true));
        }
    }

    private void addMemberWidgets(GuildView guild, int accent) {
        List<MemberView> members = GuildClientData.members();
        int pages = Math.max(1, (members.size() + MEMBERS_PER_PAGE - 1) / MEMBERS_PER_PAGE);
        this.memberPage = Math.max(0, Math.min(this.memberPage, pages - 1));
        UUID self = this.minecraft.player == null ? null : this.minecraft.player.getUUID();
        int start = this.memberPage * MEMBERS_PER_PAGE;

        for (int i = 0; i < MEMBERS_PER_PAGE; i++) {
            int index = start + i;
            if (index >= members.size()) {
                break;
            }
            MemberView member = members.get(index);
            boolean isSelf = self != null && self.equals(member.uuid());
            int rowY = this.contentY + 12 + i * 22;
            int right = this.contentX + CONTENT_WIDTH;

            boolean canKick = guild.selfRank().atLeast(GuildRank.OFFICER)
                    && !isSelf
                    && member.rank() != GuildRank.LEADER
                    && (guild.selfRank() == GuildRank.LEADER || member.rank() == GuildRank.MEMBER);
            if (canKick) {
                GlyphButton kick = new GlyphButton(right - 14, rowY + 5, 12, 12,
                        "X", button -> this.confirmKick(member), GuildTheme.DANGER,
                        Component.translatable("guildcraft.gui.kick"), true);
                this.addRenderableWidget(kick);
            }

            if (guild.selfRank() == GuildRank.LEADER && !isSelf) {
                if (member.rank() == GuildRank.MEMBER) {
                    GlyphButton promote = new GlyphButton(right - 29, rowY + 5, 12, 12,
                            "+", button -> GuildNetwork.sendToServer(GuildActionPayload.target(
                            GuildActionPayload.Action.PROMOTE, member.uuid())),
                            accent, Component.translatable("guildcraft.gui.promote"));
                    this.addRenderableWidget(promote);
                } else if (member.rank() == GuildRank.OFFICER) {
                    GlyphButton demote = new GlyphButton(right - 29, rowY + 5, 12, 12,
                            "-", button -> GuildNetwork.sendToServer(GuildActionPayload.target(
                            GuildActionPayload.Action.DEMOTE, member.uuid())),
                            accent, Component.translatable("guildcraft.gui.demote"));
                    this.addRenderableWidget(demote);
                }
            }
        }

        if (pages > 1) {
            int pagerY = this.contentY + 132;
            int right = this.contentX + CONTENT_WIDTH;
            this.addRenderableWidget(new GlyphButton(right - 48, pagerY, 14, 14, "<",
                    button -> {
                        this.memberPage = Math.max(0, this.memberPage - 1);
                        this.refreshWidgets();
                    }, accent, Component.translatable("guildcraft.gui.previous")));
            this.addRenderableWidget(new GlyphButton(right - 14, pagerY, 14, 14, ">",
                    button -> {
                        this.memberPage = Math.min(pages - 1, this.memberPage + 1);
                        this.refreshWidgets();
                    }, accent, Component.translatable("guildcraft.gui.next")));
        }
    }

    private void addBrowseWidgets(@Nullable GuildView guild, int accent) {
        int right = this.contentX + CONTENT_WIDTH;
        int topY = guild == null ? this.panelY + 46 : this.contentY - 4;
        int buttonHeight = guild == null ? 16 : 14;
        if (guild == null) {
            this.addRenderableWidget(new GuildButton(right - 116, topY, 54, buttonHeight,
                    Component.translatable("guildcraft.gui.back"),
                    button -> this.setPage(Page.OVERVIEW), accent, false));
        }
        this.addRenderableWidget(new GuildButton(right - 56, topY, 56, buttonHeight,
                Component.translatable("guildcraft.gui.refresh"),
                button -> GuildNetwork.sendToServer(GuildActionPayload.simple(
                        GuildActionPayload.Action.REQUEST_SYNC)), accent, false));

        List<GuildSummary> guilds = GuildClientData.publicGuilds();
        int pages = Math.max(1, (guilds.size() + GUILDS_PER_PAGE - 1) / GUILDS_PER_PAGE);
        this.browsePage = Math.max(0, Math.min(this.browsePage, pages - 1));
        int start = this.browsePage * GUILDS_PER_PAGE;
        for (int i = 0; i < GUILDS_PER_PAGE; i++) {
            int index = start + i;
            if (index >= guilds.size()) {
                break;
            }
            GuildSummary summary = guilds.get(index);
            if (guild == null && summary.open()) {
                int rowY = this.contentY + 12 + i * 24;
                this.addRenderableWidget(new GuildButton(right - 48, rowY + 5, 44, 14,
                        Component.translatable("guildcraft.gui.join"),
                        button -> GuildNetwork.sendToServer(GuildActionPayload.target(
                                GuildActionPayload.Action.JOIN_PUBLIC, summary.id())),
                        accent, true));
            }
        }

        if (pages > 1) {
            int pagerY = this.contentY + 136;
            this.addRenderableWidget(new GlyphButton(right - 48, pagerY, 14, 14, "<",
                    button -> {
                        this.browsePage = Math.max(0, this.browsePage - 1);
                        this.refreshWidgets();
                    }, accent, Component.translatable("guildcraft.gui.previous")));
            this.addRenderableWidget(new GlyphButton(right - 14, pagerY, 14, 14, ">",
                    button -> {
                        this.browsePage = Math.min(pages - 1, this.browsePage + 1);
                        this.refreshWidgets();
                    }, accent, Component.translatable("guildcraft.gui.next")));
        }
    }

    private void confirmKick(MemberView member) {
        this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                GuildNetwork.sendToServer(GuildActionPayload.target(
                        GuildActionPayload.Action.KICK, member.uuid()));
            }
            this.minecraft.setScreen(this);
        }, Component.translatable("guildcraft.gui.confirm_kick_title"),
                Component.translatable("guildcraft.gui.confirm_kick", member.name())));
    }

    private void confirmLeave(GuildView guild) {
        this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                GuildNetwork.sendToServer(GuildActionPayload.simple(
                        GuildActionPayload.Action.LEAVE));
            }
            this.minecraft.setScreen(this);
        }, Component.translatable("guildcraft.gui.confirm_leave_title"),
                Component.translatable("guildcraft.gui.confirm_leave", guild.name())));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        GuildView guild = GuildClientData.guild();
        int accent = guild == null ? GuildTheme.ACCENT : guild.color();

        GuildTheme.backdrop(graphics, this.width, this.height, accent, GuildAnimation.progress(this.openedAt));
        float animation = GuildAnimation.progress(this.openedAt);
        GuildAnimation.push(graphics, animation, this.width / 2, this.height / 2);
        GuildTheme.panel(graphics, this.panelX, this.panelY, GuildTheme.WIDTH, GuildTheme.HEIGHT, accent);
        this.drawHeader(graphics, guild, accent);

        if (!GuildClientData.hasSynced()) {
            this.drawLoading(graphics);
        } else {
            if (guild != null) {
                this.drawSidebar(graphics, guild, accent);
            } else {
                this.drawEmptySidebar(graphics, accent);
            }

            if (this.page == Page.BROWSE) {
                this.drawBrowse(graphics, guild, accent, mouseX, mouseY);
            } else if (guild == null) {
                this.drawWelcome(graphics, accent);
            } else if (this.page == Page.MEMBERS) {
                this.drawMembers(graphics, guild, accent, mouseX, mouseY);
            } else {
                this.drawOverview(graphics, guild, accent, mouseX, mouseY);
            }
        }

        this.drawFooter(graphics);
        GuildAnimation.pop(graphics);

        if (animation < 1.0F) {
            this.drawToast(graphics);
            return;
        }

        for (var renderable : this.renderables) {
            renderable.render(graphics, mouseX, mouseY, partialTick);
        }
        this.drawTooltips(graphics, mouseX, mouseY);
        this.drawToast(graphics);
    }

    private void drawHeader(GuiGraphics graphics, @Nullable GuildView guild, int accent) {
        GuildTheme.title(graphics, this.font, this.title, this.panelX, this.panelY, GuildTheme.WIDTH, GuildTheme.TEXT);
    }

    private void drawSidebar(GuiGraphics graphics, GuildView guild, int accent) {
        int x = this.panelX + 10;
        int y = this.panelY + 42;
        int width = 122;
        GuildTheme.card(graphics, x, y, width, 168);
        GuildTheme.emblem(graphics, guild.avatar(), x + 45, y + 8, 32, accent, true);

        List<FormattedCharSequence> nameLines = this.font.split(Component.literal(guild.name()), 108);
        int nameY = y + 54;
        for (int i = 0; i < Math.min(2, nameLines.size()); i++) {
            graphics.drawCenteredString(this.font, nameLines.get(i), x + width / 2, nameY + i * 10,
                    GuildTheme.TEXT);
        }

        Component tag = Component.literal("[" + guild.tag() + "]");
        int tagWidth = this.font.width(tag) + 10;
        GuildTheme.pill(graphics, this.font, tag, x + width / 2 - tagWidth / 2,
                nameY + Math.min(2, nameLines.size()) * 10 + 2, accent);

        int statsY = y + 92;
        String memberText = guild.memberCount() + " / " + guild.maxMembers();
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.stats.members"),
                x + 8, statsY, GuildTheme.MUTED, false);
        graphics.drawString(this.font, memberText,
                x + width - 8 - this.font.width(memberText), statsY, GuildTheme.TEXT, false);

        GuildTheme.divider(graphics, x + 8, statsY + 12, width - 16);
        int lineY = statsY + 18;
        this.drawSidebarLine(graphics, x + 8, lineY, Component.translatable("guildcraft.gui.kills"),
                Component.literal(GuildTheme.compact(guild.kills())), width - 16);
        this.drawSidebarLine(graphics, x + 8, lineY + 12, Component.translatable("guildcraft.gui.created"),
                Component.literal(GuildTheme.date(guild.createdAt())), width - 16);

        String leaderName = GuildClientData.members().stream()
                .filter(member -> member.rank() == GuildRank.LEADER)
                .map(MemberView::name)
                .findFirst()
                .orElse("-");
        this.drawSidebarLine(graphics, x + 8, lineY + 24, Component.translatable("guildcraft.gui.leader"),
                Component.literal(leaderName), width - 16);

        int online = (int) GuildClientData.members().stream().filter(MemberView::online).count();
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.online", online),
                x + 8, lineY + 38, GuildTheme.MUTED, false);
    }

    private void drawSidebarLine(GuiGraphics graphics, int x, int y, Component label, Component value, int width) {
        graphics.drawString(this.font, label, x, y, GuildTheme.MUTED, false);
        String text = this.font.plainSubstrByWidth(value.getString(), width - 52);
        graphics.drawString(this.font, text, x + width - this.font.width(text), y, GuildTheme.TEXT, false);
    }

    private void drawEmptySidebar(GuiGraphics graphics, int accent) {
        int x = this.panelX + 10;
        int y = this.panelY + 42;
        int width = 122;
        GuildTheme.card(graphics, x, y, width, 168);
        GuildTheme.emblem(graphics, "shield", x + 37, y + 20, 48, GuildTheme.MUTED, false);
        graphics.drawCenteredString(this.font, Component.translatable("guildcraft.gui.no_guild.title"),
                x + width / 2, y + 76, GuildTheme.TEXT);
        GuildTheme.drawWrapped(graphics, this.font,
                Component.translatable("guildcraft.gui.no_guild.desc"),
                x + 10, y + 90, width - 20, 5, GuildTheme.MUTED);
        graphics.drawCenteredString(this.font, Component.translatable("guildcraft.gui.key_hint"),
                x + width / 2, y + 148, GuildTheme.DIM);
    }

    private void drawOverview(GuiGraphics graphics, GuildView guild, int accent, int mouseX, int mouseY) {
        GuildTheme.sectionTitle(graphics, this.font,
                Component.translatable("guildcraft.gui.about"), this.contentX, this.contentY, accent);
        Component description = guild.description().isBlank()
                ? Component.translatable("guildcraft.gui.no_description")
                : Component.literal(guild.description());
        GuildTheme.drawWrapped(graphics, this.font, description, this.contentX, this.contentY + 12,
                CONTENT_WIDTH - 4, 2, guild.description().isBlank() ? GuildTheme.DIM : GuildTheme.MUTED);

        int motdY = this.contentY + 36;
        GuildTheme.card(graphics, this.contentX, motdY, CONTENT_WIDTH, 20);
        Component motdLabel = Component.translatable("guildcraft.gui.motd");
        graphics.drawString(this.font, motdLabel, this.contentX + 7, motdY + 6, GuildTheme.accentText(accent), false);
        int motdX = this.contentX + 7 + this.font.width(motdLabel) + 6;
        String motd = this.font.plainSubstrByWidth(guild.motd().isBlank()
                ? Component.translatable("guildcraft.gui.no_motd").getString()
                : guild.motd(), this.contentX + CONTENT_WIDTH - 6 - motdX);
        graphics.drawString(this.font, motd, motdX, motdY + 6,
                guild.motd().isBlank() ? GuildTheme.DIM : GuildTheme.TEXT, false);

        int statsY = this.contentY + 60;
        int online = (int) GuildClientData.members().stream().filter(MemberView::online).count();
        GuildTheme.statBox(graphics, this.font, this.contentX, statsY, 84,
                Component.translatable("guildcraft.gui.stats.online"),
                Component.literal(Integer.toString(online)), accent);
        GuildTheme.statBox(graphics, this.font, this.contentX + 90, statsY, 84,
                Component.translatable("guildcraft.gui.stats.members"),
                Component.literal(guild.memberCount() + " / " + guild.maxMembers()), accent);
        GuildTheme.statBox(graphics, this.font, this.contentX + 180, statsY, 86,
                Component.translatable("guildcraft.gui.stats.kills"),
                Component.literal(GuildTheme.compact(guild.kills())), accent);

        int inviteY = this.contentY + 112;
        if (guild.selfRank().atLeast(GuildRank.OFFICER)) {
            graphics.drawString(this.font, Component.translatable("guildcraft.gui.invite_player"),
                    this.contentX, inviteY - 9, GuildTheme.MUTED, false);
        } else {
            graphics.drawString(this.font, Component.translatable("guildcraft.gui.members_only_invite"),
                    this.contentX, inviteY + 4, GuildTheme.DIM, false);
        }

        int infoY = this.contentY + 138;
        // Footer already contains the guild-chat hint; keep this area clean.

        if (!guild.description().isBlank()
                && mouseX >= this.contentX && mouseX <= this.contentX + CONTENT_WIDTH
                && mouseY >= this.contentY + 10 && mouseY <= this.contentY + 32) {
            graphics.renderTooltip(this.font, Component.literal(guild.description()), mouseX, mouseY);
        }
    }

    private void drawMembers(GuiGraphics graphics, GuildView guild, int accent, int mouseX, int mouseY) {
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.members.title"),
                this.contentX, this.contentY, GuildTheme.TEXT, false);
        String count = guild.memberCount() + " / " + guild.maxMembers();
        graphics.drawString(this.font, count, this.contentX + CONTENT_WIDTH - this.font.width(count),
                this.contentY, GuildTheme.MUTED, false);

        List<MemberView> members = GuildClientData.members();
        int pages = Math.max(1, (members.size() + MEMBERS_PER_PAGE - 1) / MEMBERS_PER_PAGE);
        int start = this.memberPage * MEMBERS_PER_PAGE;

        for (int i = 0; i < MEMBERS_PER_PAGE; i++) {
            int index = start + i;
            if (index >= members.size()) {
                break;
            }
            MemberView member = members.get(index);
            int rowY = this.contentY + 12 + i * 22;
            boolean hovered = mouseX >= this.contentX && mouseX <= this.contentX + CONTENT_WIDTH
                    && mouseY >= rowY && mouseY <= rowY + 20;
            GuildTheme.row(graphics, this.contentX, rowY, CONTENT_WIDTH, 20, hovered);

            GuildTheme.head(graphics, member.uuid(), this.contentX + 4, rowY + 3, 14);
            if (member.online()) {
                graphics.fill(this.contentX + 16, rowY + 15, this.contentX + 19, rowY + 18,
                        GuildTheme.SUCCESS);
            }

            Component name = Component.literal(member.name());
            if (member.rank() == GuildRank.LEADER) {
                graphics.drawString(this.font, Component.literal("*"), this.contentX + 23, rowY + 4,
                        GuildTheme.GOLD, false);
                graphics.drawString(this.font, name, this.contentX + 32, rowY + 4, GuildTheme.TEXT, false);
            } else {
                graphics.drawString(this.font, name, this.contentX + 23, rowY + 4,
                        member.online() ? GuildTheme.TEXT : GuildTheme.MUTED, false);
            }
            graphics.drawString(this.font, Component.translatable(member.rank().translationKey()),
                    this.contentX + 23, rowY + 12,
                    member.rank() == GuildRank.LEADER ? GuildTheme.GOLD
                            : member.rank() == GuildRank.OFFICER ? GuildTheme.accentText(accent)
                            : GuildTheme.DIM, false);

            String contribution = Component.translatable("guildcraft.gui.member_kills",
                    GuildTheme.compact(member.contribution())).getString();
            graphics.drawString(this.font, contribution,
                    this.contentX + CONTENT_WIDTH - 48 - this.font.width(contribution), rowY + 7,
                    GuildTheme.MUTED, false);
        }

        if (pages > 1) {
            String pageText = (this.memberPage + 1) + " / " + pages;
            graphics.drawString(this.font, pageText,
                    this.contentX + CONTENT_WIDTH - 78 - this.font.width(pageText),
                    this.contentY + 139, GuildTheme.MUTED, false);
        }
    }

    private void drawBrowse(GuiGraphics graphics, @Nullable GuildView guild, int accent, int mouseX, int mouseY) {
        int headerY = guild == null ? this.panelY + 46 : this.contentY;
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.browse.title"),
                this.contentX, headerY, GuildTheme.TEXT, false);
        List<GuildSummary> guilds = GuildClientData.publicGuilds();
        int rowsY = this.contentY + 12;
        if (guilds.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable("guildcraft.gui.browse.empty"),
                    this.contentX + CONTENT_WIDTH / 2, this.contentY + 60, GuildTheme.DIM);
            return;
        }

        int pages = Math.max(1, (guilds.size() + GUILDS_PER_PAGE - 1) / GUILDS_PER_PAGE);
        int start = this.browsePage * GUILDS_PER_PAGE;
        for (int i = 0; i < GUILDS_PER_PAGE; i++) {
            int index = start + i;
            if (index >= guilds.size()) {
                break;
            }
            GuildSummary summary = guilds.get(index);
            int rowY = rowsY + i * 24;
            boolean hovered = mouseX >= this.contentX && mouseX <= this.contentX + CONTENT_WIDTH
                    && mouseY >= rowY && mouseY <= rowY + 24;
            GuildTheme.row(graphics, this.contentX, rowY, CONTENT_WIDTH, 24, hovered);
            GuildTheme.emblem(graphics, summary.avatar(), this.contentX + 3, rowY + 3, 18,
                    summary.color(), false);

            Component name = Component.literal("[" + summary.tag() + "] ").withStyle(
                    Style.EMPTY.withColor(summary.color()));
            graphics.drawString(this.font, name.copy().append(Component.literal(summary.name())),
                    this.contentX + 25, rowY + 3, GuildTheme.TEXT, false);
            String description = summary.description().isBlank()
                    ? Component.translatable("guildcraft.gui.browse.no_description").getString()
                    : this.font.plainSubstrByWidth(summary.description(), 142);
            graphics.drawString(this.font, description, this.contentX + 25, rowY + 13, GuildTheme.DIM, false);

            String members = summary.members() + "/" + summary.maxMembers();
            graphics.drawString(this.font, members,
                    this.contentX + CONTENT_WIDTH - 52 - this.font.width(members), rowY + 4,
                    GuildTheme.MUTED, false);

            if (guild == null && !summary.open()) {
                graphics.drawString(this.font, Component.translatable("guildcraft.gui.closed"),
                        this.contentX + CONTENT_WIDTH - 48, rowY + 8, GuildTheme.DANGER, false);
            } else if (guild != null && guild.id().equals(summary.id())) {
                graphics.drawString(this.font, Component.translatable("guildcraft.gui.your_guild"),
                        this.contentX + CONTENT_WIDTH - 52, rowY + 8, GuildTheme.SUCCESS, false);
            }
        }

        if (pages > 1) {
            String pageText = (this.browsePage + 1) + " / " + pages;
            graphics.drawString(this.font, pageText,
                    this.contentX + CONTENT_WIDTH - 78 - this.font.width(pageText),
                    this.contentY + 139, GuildTheme.MUTED, false);
        }
    }

    private void drawWelcome(GuiGraphics graphics, int accent) {
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.welcome.title"),
                this.contentX, this.contentY + 2, GuildTheme.TEXT, false);
        GuildTheme.drawWrapped(graphics, this.font,
                Component.translatable("guildcraft.gui.welcome.desc"),
                this.contentX, this.contentY + 14, CONTENT_WIDTH, 2, GuildTheme.MUTED);

        int bulletY = this.contentY + 38;
        String[] bullets = {
                "guildcraft.gui.welcome.bullet1",
                "guildcraft.gui.welcome.bullet2",
                "guildcraft.gui.welcome.bullet3"
        };
        for (int i = 0; i < bullets.length; i++) {
            graphics.fill(this.contentX, bulletY + i * 9 + 3, this.contentX + 3, bulletY + i * 9 + 6, GuildTheme.accentText(accent));
            graphics.drawString(this.font, Component.translatable(bullets[i]),
                    this.contentX + 7, bulletY + i * 9, GuildTheme.MUTED, false);
        }

        List<InviteView> invites = GuildClientData.invites();
        graphics.drawString(this.font, Component.translatable("guildcraft.gui.invites", invites.size()),
                this.contentX, this.contentY + 90, GuildTheme.TEXT, false);
        if (invites.isEmpty()) {
            GuildTheme.drawWrapped(graphics, this.font,
                    Component.translatable("guildcraft.gui.no_invites"),
                    this.contentX, this.contentY + 100, CONTENT_WIDTH, 2, GuildTheme.DIM);
            return;
        }
        int rowY = this.contentY + 96;
        for (int i = 0; i < Math.min(3, invites.size()); i++) {
            InviteView invite = invites.get(i);
            int y = rowY + i * 17;
            GuildTheme.row(graphics, this.contentX, y, CONTENT_WIDTH, 17, false);
            graphics.fill(this.contentX + 1, y + 1, this.contentX + 3, y + 16, 0xFF000000 | invite.color());
            Component inviter = Component.translatable("guildcraft.gui.invited_by", invite.invitedBy());
            graphics.drawString(this.font, Component.literal("[" + invite.guildTag() + "] " + invite.guildName()),
                    this.contentX + 6, y + 1, GuildTheme.TEXT, false);
            graphics.drawString(this.font, inviter, this.contentX + 6, y + 9, GuildTheme.DIM, false);
        }
    }

    private void drawFooter(GuiGraphics graphics) {
        GuildTheme.divider(graphics, this.panelX + 10, this.panelY + 214,
                GuildTheme.WIDTH - 20);
        Component footer = Component.translatable("guildcraft.gui.footer");
        graphics.drawString(this.font, footer, this.panelX + GuildTheme.WIDTH - 10 - this.font.width(footer),
                this.panelY + 219, GuildTheme.DIM, false);
    }

    private void drawLoading(GuiGraphics graphics) {
        int centerX = this.panelX + GuildTheme.WIDTH / 2;
        int centerY = this.panelY + 128;
        graphics.drawCenteredString(this.font, Component.translatable("guildcraft.gui.syncing"),
                centerX, centerY, GuildTheme.MUTED);
        int barWidth = 140;
        int x = centerX - barWidth / 2;
        int y = centerY + 14;
        graphics.fill(x, y, x + barWidth, y + 3, GuildTheme.SURFACE);
        int offset = (int) ((System.currentTimeMillis() / 4L) % (barWidth + 30)) - 30;
        int from = Math.max(0, offset);
        int to = Math.min(barWidth, offset + 30);
        if (to > from) {
            graphics.fill(x + from, y, x + to, y + 3, GuildTheme.ACCENT);
        }
    }

    private void drawTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        for (var renderable : this.renderables) {
            if (renderable instanceof GlyphButton glyph && glyph.isHovered()) {
                graphics.renderTooltip(this.font, glyph.tooltip(), mouseX, mouseY);
                return;
            }
        }
    }

    private void drawToast(GuiGraphics graphics) {
        GuildClientData.Toast toast = GuildClientData.toast();
        if (toast == null) {
            return;
        }
        List<FormattedCharSequence> lines = this.font.split(toast.message(), 320);
        int width = 0;
        for (FormattedCharSequence line : lines) {
            width = Math.max(width, this.font.width(line));
        }
        width += 24;
        int height = lines.size() * 10 + 12;
        int x = (this.width - width) / 2;
        int y = this.height - height - 16;
        GuildTheme.toast(graphics, x, y, width, height, toast.success());
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(this.font, lines.get(i), x + 12, y + 7 + i * 10,
                    toast.success() ? GuildTheme.TEXT : GuildTheme.DANGER, false);
        }
    }

}


