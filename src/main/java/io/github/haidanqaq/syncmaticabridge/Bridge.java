package io.github.haidanqaq.syncmaticabridge;

import ch.endte.syncmatica.Feature;
import ch.endte.syncmatica.Syncmatica;
import ch.endte.syncmatica.communication.ClientCommunicationManager;
import ch.endte.syncmatica.data.ServerPlacement;
import ch.endte.syncmatica.extended_core.PlayerIdentifier;
import ch.endte.syncmatica.litematica.LitematicManager;
import ch.endte.syncmatica.litematica.schematic.FileType;
import ch.endte.syncmatica.util.SyncmaticaUtil;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

public final class Bridge {
    static final Logger LOG = LoggerFactory.getLogger("Syncmatica Bridge");
    private static final String KEY = "syncmatica_bridge.";
    private static final Bridge INSTANCE = new Bridge();
    private final Deque<UploadQueue.Job> pending = new ArrayDeque<>();
    private ClientPacketListener connection;
    private long joined;
    private boolean handshakeNotice;
    private QueuedShare exchange;
    private UploadQueue.Job active;

    private Bridge() {}

    static Component message(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    public static void selectServer(SchematicPlacement schematic) {
        Minecraft client = Minecraft.getInstance();
        client.gui.setScreen(new BridgeScreen(client.gui.screen(), schematic));
    }

    static boolean isCurrentServer(Minecraft client, ServerData server) {
        ServerData current = client.getCurrentServer();
        return !client.hasSingleplayerServer() && current != null && server != null
                && sameServer(current.ip, server.ip);
    }

    static boolean sameServer(String first, String second) {
        return first != null && second != null
                && ServerAddress.isValidAddress(first) && ServerAddress.isValidAddress(second)
                && UploadQueue.addressKey(first).equals(UploadQueue.addressKey(second));
    }

    static Component enqueue(Minecraft client, SchematicPlacement schematic, ServerData server) {
        try {
            Path source = schematic.getSchematicFile();
            if (client.level == null || source == null || FileType.fromFile(source) != FileType.LITEMATICA_SCHEMATIC) {
                return message("status.invalid");
            }
            ServerPlacement placement = snapshotPlacement(client, schematic, source);
            if (placement.getHash() == null) {
                return message("status.invalid");
            }
            String displayName = ServerAddressDisplay.of(server.name, server.ip).name();
            var submission = new UploadQueue(client).add(client.getUser().getProfileId(), server.ip, displayName,
                    placement, source);
            if (isCurrentServer(client, server)) {
                if (INSTANCE.connection == client.getConnection()) {
                    INSTANCE.prioritize(submission.job());
                }
                return message("status.current", displayName);
            }
            return message(submission.added() ? "status.queued" : "status.duplicate", displayName);
        } catch (IOException | RuntimeException error) {
            LOG.warn("Could not save a schematic share", error);
            return message("status.save_failed");
        }
    }

    private static ServerPlacement snapshotPlacement(Minecraft client, SchematicPlacement schematic, Path source) {
        // Capture the placement even on a server where Syncmatica has no active context.
        var placement = new ServerPlacement(UUID.randomUUID(), source, schematic.getName(),
                PlayerIdentifier.MISSING_PLAYER);
        placement.move(client.level.dimension().identifier().toString(), schematic.getOrigin(),
                schematic.getRotation(), schematic.getMirror());
        var manager = LitematicManager.getInstance();
        var defaultPositions = schematic.getSchematic().getAreaPositions();
        for (var subRegion : schematic.getAllSubRegionsPlacements()) {
            if (manager.isSubregionModified(subRegion, defaultPositions.get(subRegion.getName()))) {
                placement.getSubRegionData().modify(subRegion.getName(), subRegion.getPos(),
                        subRegion.getRotation(), subRegion.getMirror());
            }
        }
        var info = SyncmaticaUtil.litematicPeek(source);
        if (info != null && info.getRight() != null) {
            var schema = info.getRight();
            placement.setVersion(schema.litematicVersion(), schema.minecraftDataVersion());
        }
        return placement;
    }

    private void prioritize(UploadQueue.Job job) {
        if (!isUploading(job)) {
            pending.removeIf(item -> item.id().equals(job.id()));
            pending.addFirst(job);
        }
    }

    public static void openQueue(Minecraft client) {
        client.gui.setScreen(new BridgeScreen(client.gui.screen(), null));
    }

    static boolean isUploading(UploadQueue.Job job) {
        return INSTANCE.active != null && INSTANCE.active.id().equals(job.id());
    }

    static void remove(Minecraft client, UploadQueue.Job job) throws IOException {
        new UploadQueue(client).remove(job);
        INSTANCE.pending.removeIf(item -> item.id().equals(job.id()));
    }

    static void retry(Minecraft client) {
        INSTANCE.reload(client, client.getCurrentServer());
        INSTANCE.joined = System.nanoTime();
        INSTANCE.handshakeNotice = false;
    }

    public static void tick(Minecraft client) {
        INSTANCE.update(client);
    }

    private void update(Minecraft client) {
        ClientPacketListener current = client.getConnection();
        ServerData server = client.getCurrentServer();
        if (client.hasSingleplayerServer() || server == null || current == null
                || !current.getConnection().isConnected()) {
            current = null;
        }
        if (connection != current) {
            if (exchange != null) {
                if (!exchange.isFinished()) {
                    exchange.abort("disconnected", false);
                }
                finish(client);
            }
            connection = current;
            pending.clear();
            if (current != null) {
                retry(client);
            }
        }
        if (current == null) {
            return;
        }
        if (exchange != null) {
            exchange.poll();
            if (exchange.isFinished()) {
                finish(client);
            }
            return;
        }
        if (pending.isEmpty()) {
            return;
        }

        var context = Syncmatica.getContext(Syncmatica.CLIENT_CONTEXT);
        if (context == null || !context.isStarted()
                || !(context.getCommunicationManager() instanceof ClientCommunicationManager manager)
                || manager.getServer().clientPlayNetworkHandler != current
                || manager.getServer().getFeatureSet() == null) {
            if (!handshakeNotice && System.nanoTime() - joined > Duration.ofSeconds(15).toNanos()) {
                notify(client, message("status.waiting"));
                handshakeNotice = true;
            }
            return;
        }

        UploadQueue.Job job = pending.removeFirst();
        UploadQueue queue = new UploadQueue(client);
        try {
            ServerPlacement placement = ServerPlacement.fromJson(job.placement(), context);
            if (placement == null) {
                fail(client, job, "file");
                return;
            }
            ServerPlacement existing = context.getSyncmaticManager().getPlacement(job.id());
            if (existing != null) {
                if (existing.getHash().equals(placement.getHash())) {
                    complete(client, job);
                } else {
                    fail(client, job, "conflict");
                }
                return;
            }
            var owner = context.getPlayerIdentifierProvider().createOrGet(
                    client.getUser().getProfileId(), client.getUser().getName());
            placement.setOwner(owner);
            placement.setLastModifiedBy(owner);
            if (placement.getSubRegionData().isModified()
                    && !manager.getServer().getFeatureSet().hasFeature(Feature.CORE_EX)) {
                fail(client, job, "features");
                return;
            }
            UploadQueue.verify(queue.snapshot(job), placement.getHash());
            exchange = new QueuedShare(context, manager.getServer(), placement, queue.snapshot(job));
            active = job;
            manager.startExchange(exchange);
        } catch (IOException | RuntimeException error) {
            LOG.warn("Could not send queued share {}", job.id(), error);
            if (exchange != null) {
                exchange.abort("file", true);
                finish(client);
            } else {
                fail(client, job, "file");
            }
        }
    }

    private void reload(Minecraft client, ServerData server) {
        pending.clear();
        if (server == null || client.hasSingleplayerServer()) {
            return;
        }
        try {
            String current = UploadQueue.addressKey(server.ip);
            for (UploadQueue.Job job : new UploadQueue(client).read()) {
                if (!isUploading(job) && job.account().equals(client.getUser().getProfileId())
                        && UploadQueue.addressKey(job.address()).equals(current)) {
                    pending.add(job);
                }
            }
        } catch (IOException | RuntimeException error) {
            LOG.warn("Could not load the sharing queue", error);
            notify(client, message("status.read_failed"));
        }
    }

    private void finish(Minecraft client) {
        if (exchange.isSuccessful()) {
            complete(client, active);
        } else {
            fail(client, active, exchange.failure());
        }
        exchange = null;
        active = null;
    }

    private static void complete(Minecraft client, UploadQueue.Job job) {
        try {
            new UploadQueue(client).remove(job);
            notify(client, message("status.uploaded", name(job)));
        } catch (IOException error) {
            LOG.warn("Could not clear confirmed share {}", job.id(), error);
            notify(client, message("status.cleanup_failed", name(job)));
        }
    }

    private static void fail(Minecraft client, UploadQueue.Job job, String reason) {
        try {
            new UploadQueue(client).write(job.withError(reason));
        } catch (IOException error) {
            LOG.warn("Could not update failed share {}", job.id(), error);
        }
        notify(client, message("status.failed", name(job), message("error." + reason)));
    }

    static String name(UploadQueue.Job job) {
        var name = job.placement().get("display_name");
        return name != null && name.isJsonPrimitive() ? name.getAsString() : job.id().toString();
    }

    private static void notify(Minecraft client, Component message) {
        client.gui.hud.getChat().addClientSystemMessage(message);
    }
}
