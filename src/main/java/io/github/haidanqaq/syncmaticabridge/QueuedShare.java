package io.github.haidanqaq.syncmaticabridge;

import ch.endte.syncmatica.Context;
import ch.endte.syncmatica.communication.ExchangeTarget;
import ch.endte.syncmatica.communication.exchange.AbstractExchange;
import ch.endte.syncmatica.communication.exchange.UploadExchange;
import ch.endte.syncmatica.data.ServerPlacement;
import ch.endte.syncmatica.network.PacketType;
import net.minecraft.network.FriendlyByteBuf;

import java.io.FileNotFoundException;
import java.nio.file.Path;
import java.time.Duration;

final class QueuedShare extends AbstractExchange {
    private static final long TIMEOUT = Duration.ofSeconds(45).toNanos();
    private final ServerPlacement placement;
    private final Path file;
    private UploadExchange upload;
    private long progress = System.nanoTime();
    private String failure = "disconnected";

    QueuedShare(Context context, ExchangeTarget target, ServerPlacement placement, Path file) {
        super(target, context);
        this.placement = placement;
        this.file = file;
    }

    @Override
    public void init() {
        getManager().sendMetaData(placement, getPartner());
    }

    @Override
    public boolean checkPacket(PacketType type, FriendlyByteBuf buffer) {
        return (type == PacketType.REQUEST_LITEMATIC || type == PacketType.REGISTER_METADATA
                || type == PacketType.CANCEL_SHARE)
                && buffer.readableBytes() >= 16 && checkUUID(buffer, placement.getId());
    }

    @Override
    public void handle(PacketType type, FriendlyByteBuf buffer) {
        switch (type) {
            case REGISTER_METADATA -> {
                ServerPlacement confirmed = getManager().receiveMetaData(buffer, getPartner());
                if (!placement.getHash().equals(confirmed.getHash())) {
                    failure = "conflict";
                    close(false);
                    return;
                }
                getContext().getSyncmaticManager().addPlacement(confirmed);
                succeed();
            }
            case CANCEL_SHARE -> {
                failure = "rejected";
                close(false);
            }
            case REQUEST_LITEMATIC -> {
                if (upload != null) {
                    return;
                }
                try {
                    upload = new UploadExchange(placement, file, getPartner(), getContext()) {
                        @Override
                        public void handle(PacketType packetType, FriendlyByteBuf packet) {
                            progress = System.nanoTime();
                            super.handle(packetType, packet);
                        }
                    };
                    progress = System.nanoTime();
                    getManager().startExchange(upload);
                } catch (FileNotFoundException error) {
                    failure = "file";
                    close(false);
                }
            }
            default -> throw new IllegalArgumentException("Unexpected packet " + type);
        }
    }

    void poll() {
        if (!isFinished()) {
            if (upload != null && upload.isFinished() && !upload.isSuccessful()) {
                abort("rejected", false);
            } else if (System.nanoTime() - progress > TIMEOUT) {
                abort("timeout", true);
            }
        }
    }

    void abort(String reason, boolean connected) {
        failure = reason;
        if (upload != null && !upload.isFinished()) {
            upload.close(connected);
            getManager().notifyClose(upload);
        }
        if (!isFinished()) {
            close(false);
            getManager().notifyClose(this);
        }
    }

    String failure() {
        return failure;
    }
}
