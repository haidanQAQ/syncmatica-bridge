package io.github.haidanqaq.syncmaticabridge;

import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

final class BridgeScreen extends Screen {
    private final Screen parent;
    private final SchematicPlacement schematic;
    private final List<Row> rows = new ArrayList<>();
    private int page;
    private int selected = -1;
    private int pageSize;
    private int totalPages;
    private Component status;
    private List<Row> serverRows;

    private record Row(String label, ServerData server, UploadQueue.Job job) {}

    BridgeScreen(Screen parent, SchematicPlacement schematic) {
        super(Bridge.message(schematic == null ? "queue" : "choose"));
        this.parent = parent;
        this.schematic = schematic;
    }

    @Override
    protected void init() {
        rows.clear();
        if (schematic != null) {
            if (serverRows == null) {
                serverRows = loadServers();
            }
            rows.addAll(serverRows);
        } else {
            try {
                for (UploadQueue.Job job : new UploadQueue(minecraft).read()) {
                    if (job.account().equals(minecraft.getUser().getProfileId())) {
                        var state = Bridge.message(Bridge.isUploading(job) ? "status.uploading"
                                : job.error() == null ? "status.ready" : "error." + job.error());
                        rows.add(new Row(Bridge.name(job) + " · " + job.serverName() + " · " + state.getString(),
                                null, job));
                    }
                }
            } catch (IOException error) {
                Bridge.LOG.warn("Could not open the sharing queue", error);
                status = Bridge.message("status.read_failed");
            }
        }

        int middle = width / 2;
        int rowWidth = Math.min(width - 24, 420);
        pageSize = Math.max(1, (height - 108) / 22);
        totalPages = Math.max(1, (rows.size() + pageSize - 1) / pageSize);
        page = Math.clamp(page, 0, totalPages - 1);
        if (selected >= rows.size()) {
            selected = -1;
        }
        for (int row = 0; row < pageSize && page * pageSize + row < rows.size(); row++) {
            int index = page * pageSize + row;
            String label = (index == selected ? "> " : "") + rows.get(index).label();
            label = font.plainSubstrByWidth(label, rowWidth - 12);
            addRenderableWidget(Button.builder(Component.literal(label), button -> {
                selected = index;
                rebuildWidgets();
            }).bounds(middle - rowWidth / 2, 35 + row * 22, rowWidth, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1))
                .bounds(middle - 72, height - 70, 24, 20).build()).active = page > 0;
        addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1))
                .bounds(middle + 48, height - 70, 24, 20).build()).active = page + 1 < totalPages;

        int controlsWidth = Math.min(366, width - 12);
        int control = (controlsWidth - 8) / 3;
        int left = (width - controlsWidth) / 2;
        addRenderableWidget(Button.builder(Bridge.message("cancel"), button -> onClose())
                .bounds(left, height - 26, control, 20).build());
        addRenderableWidget(Button.builder(Bridge.message(schematic == null ? "remove" : "queue"),
                button -> {
                    if (schematic == null) {
                        confirmRemoval();
                    } else {
                        minecraft.gui.setScreen(new BridgeScreen(this, null));
                    }
                }).bounds(left + control + 4, height - 26, control, 20).build()).active =
                schematic != null || (selected >= 0 && !Bridge.isUploading(rows.get(selected).job()));

        String action = schematic == null ? "retry" : "add";
        if (schematic != null && selected >= 0 && Bridge.isCurrentServer(minecraft, rows.get(selected).server())) {
            action = "send";
        }
        addRenderableWidget(Button.builder(Bridge.message(action), button -> {
            if (schematic == null) {
                Bridge.retry(minecraft);
                status = Bridge.message("status.retry");
            } else if (selected >= 0) {
                status = Bridge.enqueue(minecraft, schematic, rows.get(selected).server());
            }
            rebuildWidgets();
        }).bounds(left + 2 * (control + 4), height - 26, control, 20).build()).active =
                schematic == null ? minecraft.getCurrentServer() != null : selected >= 0;
    }

    private List<Row> loadServers() {
        ServerList saved = new ServerList(minecraft);
        saved.load();
        List<Row> servers = new ArrayList<>();
        boolean hasCurrent = false;
        for (int i = 0; i < saved.size(); i++) {
            ServerData server = saved.get(i);
            boolean current = Bridge.isCurrentServer(minecraft, server);
            String label = ServerAddressDisplay.of(server.name, server.ip).label();
            if (current) {
                label = Bridge.message("current_server", label).getString();
                hasCurrent = true;
            }
            servers.add(new Row(label, server, null));
        }
        ServerData current = minecraft.getCurrentServer();
        if (!hasCurrent && Bridge.isCurrentServer(minecraft, current)) {
            String label = ServerAddressDisplay.of(current.name, current.ip).label();
            servers.addFirst(new Row(Bridge.message("current_server", label).getString(), current, null));
        }
        return servers;
    }

    private void changePage(int shift) {
        page += shift;
        selected = -1;
        rebuildWidgets();
    }

    private void confirmRemoval() {
        UploadQueue.Job job = rows.get(selected).job();
        minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed && !Bridge.isUploading(job)) {
                try {
                    Bridge.remove(minecraft, job);
                    selected = -1;
                    status = null;
                } catch (IOException error) {
                    Bridge.LOG.warn("Could not remove queued share {}", job.id(), error);
                    status = Bridge.message("status.save_failed");
                }
            }
            minecraft.gui.setScreen(this);
        }, Bridge.message("remove_title"), Bridge.message("remove_detail", Bridge.name(job))));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 13, 0xffffffff);
        graphics.centeredText(font, Bridge.message("page", page + 1, totalPages), width / 2, height - 64, 0xffffffff);
        if (rows.isEmpty()) {
            graphics.centeredText(font, Bridge.message(schematic == null ? "empty_queue" : "empty_servers"),
                    width / 2, 45, 0xffcccccc);
        }
        if (status != null) {
            graphics.centeredText(font, font.plainSubstrByWidth(status.getString(), width - 12),
                    width / 2, height - 43, 0xffffffaa);
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
