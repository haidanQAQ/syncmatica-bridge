package io.github.haidanqaq.syncmaticabridge;

import ch.endte.syncmatica.data.ServerPlacement;
import ch.endte.syncmatica.util.SyncmaticaUtil;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

final class UploadQueue {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    record Job(int version, UUID id, UUID account, String address, String serverName,
               JsonObject placement, long created, String error) {
        Job withError(String value) {
            return new Job(version, id, account, address, serverName, placement, created, value);
        }
    }

    record Submission(Job job, boolean added) {}

    private final Path root;

    UploadQueue(Minecraft client) {
        this(client.gameDirectory.toPath());
    }

    UploadQueue(Path gameDirectory) {
        root = gameDirectory.resolve("syncmatica-bridge").resolve("pending");
    }

    static String addressKey(String text) {
        if (!ServerAddress.isValidAddress(text)) {
            throw new IllegalArgumentException("Invalid Minecraft server address");
        }
        ServerAddress parsed = ServerAddress.parseString(text);
        return parsed.getHost().toLowerCase(java.util.Locale.ROOT) + "/" + parsed.getPort();
    }

    List<Job> read() throws IOException {
        var jobs = new ArrayList<Job>();
        if (Files.notExists(root)) {
            return jobs;
        }
        try (var files = Files.newDirectoryStream(root, "*.json")) {
            for (Path file : files) {
                try (var reader = Files.newBufferedReader(file)) {
                    Job job = GSON.fromJson(reader, Job.class);
                    if (job == null || job.version() != 1 || job.id() == null
                            || !file.getFileName().toString().equals(job.id() + ".json")
                            || job.account() == null || job.serverName() == null || job.placement() == null
                            || !job.id().toString().equals(job.placement().get("id").getAsString())) {
                        throw new IllegalArgumentException("Invalid job");
                    }
                    addressKey(job.address());
                    jobs.add(job);
                } catch (IOException | RuntimeException error) {
                    Bridge.LOG.warn("Could not read queued schematic {}", file.getFileName(), error);
                }
            }
        }
        jobs.sort(Comparator.comparingLong(Job::created).thenComparing(Job::id));
        return jobs;
    }

    Submission add(UUID account, String address, String name, ServerPlacement placement, Path source)
            throws IOException {
        String target = addressKey(address);
        JsonObject data = placement.toJson();
        // Syncmatica can serialize an absolute path. A queue only needs the display file name.
        data.addProperty("file_name", source.getFileName().toString());
        JsonObject identity = identity(data);
        for (Job job : read()) {
            if (job.account().equals(account) && addressKey(job.address()).equals(target)
                    && identity(job.placement()).equals(identity) && Files.isRegularFile(snapshot(job))) {
                return new Submission(job, false);
            }
        }

        Job job = new Job(1, placement.getId(), account, address, name, data, System.currentTimeMillis(), null);
        Files.createDirectories(root);
        Path temp = Files.createTempFile(root, ".snapshot-", ".tmp");
        boolean committed = false;
        try {
            Files.copy(source, temp, StandardCopyOption.REPLACE_EXISTING);
            verify(temp, placement.getHash());
            force(temp);
            Files.move(temp, snapshot(job), StandardCopyOption.ATOMIC_MOVE);
            write(job);
            committed = true;
            return new Submission(job, true);
        } finally {
            Files.deleteIfExists(temp);
            if (!committed) {
                Files.deleteIfExists(snapshot(job));
            }
        }
    }

    private static JsonObject identity(JsonObject data) {
        JsonObject result = data.deepCopy();
        result.remove("id");
        // The queue already scopes jobs by account. Syncmatica assigns the owner at upload.
        result.remove("owner");
        result.remove("lastModifiedBy");
        return result;
    }

    Path snapshot(Job job) {
        return root.resolve(job.id() + ".litematic");
    }

    static void verify(Path file, UUID expected) throws IOException {
        try (var input = Files.newInputStream(file)) {
            if (!SyncmaticaUtil.createChecksum(input).equals(expected)) {
                throw new IOException("Schematic file changed or the saved copy is damaged");
            }
        } catch (NoSuchAlgorithmException error) {
            throw new IOException("Syncmatica checksum unavailable", error);
        }
    }

    void write(Job job) throws IOException {
        Path temp = Files.createTempFile(root, ".job-", ".tmp");
        try {
            Files.writeString(temp, GSON.toJson(job));
            force(temp);
            Files.move(temp, manifest(job), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    void remove(Job job) throws IOException {
        Files.deleteIfExists(manifest(job));
        try {
            Files.deleteIfExists(snapshot(job));
        } catch (IOException error) {
            Bridge.LOG.warn("Could not remove snapshot for {}", job.id(), error);
        }
    }

    private Path manifest(Job job) {
        return root.resolve(job.id() + ".json");
    }

    private static void force(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }
}
