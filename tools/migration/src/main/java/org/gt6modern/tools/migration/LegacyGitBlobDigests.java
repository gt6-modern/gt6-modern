// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Reads the raw git-blob content of legacy files at a pinned revision, so that
 * digests and sizes are independent of the working-tree checkout (LF vs CRLF).
 *
 * <p>Contract (D165, issue #355): a legacy fingerprint recorded in a committed
 * ledger must equal the digest of the pinned revision's blob content, so the
 * same value is reproduced on LF and CRLF checkouts. Reading the working tree
 * is exactly the #205-F1 defect shape: on a CRLF checkout ({@code
 * core.autocrlf=true}) files stored as LF are materialized with CRLF line
 * endings and the recorded digest matches no committed artifact.</p>
 *
 * <p>Implementation: a single long-lived {@code git cat-file --batch} child
 * process scoped to the legacy submodule working tree. Blob content is read
 * from the object database verbatim (git never applies end-of-line conversion
 * to {@code cat-file} output). Not thread-safe: requests and responses are
 * strictly interleaved on one pipe pair.</p>
 */
public final class LegacyGitBlobDigests implements AutoCloseable {

    /** Blob content digest and byte size at the pinned revision. */
    public record PinnedBlob(String sha256, long size) {
    }

    private final Process process;
    private final OutputStream stdin;
    private final InputStream stdout;
    private final String rootPath;

    private LegacyGitBlobDigests(Path legacyRoot) throws IOException {
        this.rootPath = legacyRoot.toAbsolutePath().normalize().toString();
        ProcessBuilder builder = new ProcessBuilder(
            "git", "-C", rootPath,
            "cat-file", "--batch"
        );
        builder.redirectErrorStream(false);
        this.process = builder.start();
        this.stdin = process.getOutputStream();
        this.stdout = process.getInputStream();
    }

    public static LegacyGitBlobDigests open(Path legacyRoot) throws IOException {
        return new LegacyGitBlobDigests(legacyRoot);
    }

    /**
     * Returns the SHA-256 and byte size of the blob content stored for
     * {@code path} at {@code commit} in the legacy repository. The size is the
     * committed blob size, which is checkout-independent (unlike {@code
     * Files.size} on the working tree under {@code core.autocrlf=true}).
     *
     * @throws IOException           if the git child process fails
     * @throws IOException if the pinned blob does not exist (D165: input failure)
     */
    public PinnedBlob info(String commit, String path) throws IOException {
        String request = commit + ":" + path + "\n";
        stdin.write(request.getBytes(StandardCharsets.UTF_8));
        stdin.flush();

        String header = readLine();
        String[] parts = header.trim().split(" ");
        // Batch responses do not echo the request: "<oid> blob <size>" or
        // "<req> missing" (echoed) for absent objects.
        if (parts.length < 3 || !parts[1].equals("blob")) {
            // D165 (issue #705): an unresolvable legacy root / absent pinned object is an
            // *input* failure, not an internal invariant violation. Callers must be able to
            // catch it as IOException together with the other git-process failures; throwing
            // an unchecked type here made the contract test unsatisfiable.
            throw new IOException(
                "Pinned legacy blob is missing for " + path + " at " + commit
                    + " (git answered: " + header.trim() + ")"
            );
        }
        long size;
        try {
            size = Long.parseLong(parts[2]);
        } catch (NumberFormatException exception) {
            throw new IOException("Malformed git cat-file header: " + header.trim(), exception);
        }

        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
        byte[] buffer = new byte[8192];
        long remaining = size;
        while (remaining > 0) {
            int chunk = stdout.read(buffer, 0, (int) Math.min(buffer.length, remaining));
            if (chunk < 0) {
                throw new IOException("git cat-file stream ended early for " + path);
            }
            digest.update(buffer, 0, chunk);
            remaining -= chunk;
        }
        int terminator = stdout.read();
        if (terminator != '\n') {
            throw new IOException("Missing response terminator after blob " + path);
        }
        return new PinnedBlob(HexFormat.of().formatHex(digest.digest()), size);
    }

    /**
     * Returns the SHA-256 of the blob content stored for {@code path} at
     * {@code commit} in the legacy repository.
     */
    public String sha256(String commit, String path) throws IOException {
        return info(commit, path).sha256();
    }

    /**
     * Returns the raw blob content stored for {@code path} at {@code commit}
     * in the legacy repository. Git never applies end-of-line conversion to
     * {@code cat-file} output, so the returned bytes are checkout-independent.
     *
     * @throws IOException           if the git child process fails
     * @throws IOException if the pinned blob does not exist (D165: input failure)
     */
    public byte[] content(String commit, String path) throws IOException {
        String request = commit + ":" + path + "\n";
        stdin.write(request.getBytes(StandardCharsets.UTF_8));
        stdin.flush();

        String header = readLine();
        String[] parts = header.trim().split(" ");
        if (parts.length < 3 || !parts[1].equals("blob")) {
            // See info(): D165 treats an absent pinned object as an input failure (IOException).
            throw new IOException(
                "Pinned legacy blob is missing for " + path + " at " + commit
                    + " (git answered: " + header.trim() + ")"
            );
        }
        int size;
        try {
            size = Integer.parseInt(parts[2]);
        } catch (NumberFormatException exception) {
            throw new IOException("Malformed git cat-file header: " + header.trim(), exception);
        }
        if (size < 0) {
            throw new IOException("Malformed git cat-file size: " + header.trim());
        }
        byte[] content = new byte[size];
        int filled = 0;
        while (filled < size) {
            int chunk = stdout.read(content, filled, size - filled);
            if (chunk < 0) {
                throw new IOException("git cat-file stream ended early for " + path);
            }
            filled += chunk;
        }
        int terminator = stdout.read();
        if (terminator != '\n') {
            throw new IOException("Missing response terminator after blob " + path);
        }
        return content;
    }

    /**
     * Returns all blob paths present in the tree at {@code commit}. The
     * listing is taken from the pinned tree (via {@code git ls-tree -r}), so
     * deleted, added or modified checkout files cannot change the
     * enumeration.
     *
     * @throws IOException if the git child process fails
     */
    public List<String> listBlobPaths(String commit) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(
            "git", "-C", rootPath,
            "ls-tree", "-r", "-z", "--full-tree", commit
        );
        builder.redirectErrorStream(true);
        Process listing = builder.start();
        byte[] output;
        try (InputStream stream = listing.getInputStream()) {
            output = stream.readAllBytes();
        }
        int exit;
        try {
            exit = listing.waitFor();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while listing pinned tree at " + commit, exception);
        }
        String listingOutput = new String(output, StandardCharsets.UTF_8);
        if (exit != 0) {
            throw new IOException(
                "git ls-tree failed for " + commit + " (exit " + exit + "): " + listingOutput.trim()
            );
        }
        List<String> paths = new ArrayList<>();
        for (String record : listingOutput.split("\u0000")) {
            if (record.isEmpty()) {
                continue;
            }
            int tab = record.indexOf('\t');
            if (tab < 0) {
                throw new IOException("Malformed git ls-tree record: " + record);
            }
            // git ls-tree -r emits "<mode> <type> <object-id>\t<path>".
            // Parse the type field rather than pattern-matching the whole
            // header, so blobs are selected correctly.
            String[] metadata = record.substring(0, tab).trim().split(" ");
            if (metadata.length < 3) {
                throw new IOException("Malformed git ls-tree record: " + record);
            }
            if (!metadata[1].equals("blob")) {
                continue;
            }
            paths.add(record.substring(tab + 1));
        }
        return paths;
    }

    private String readLine() throws IOException {
        StringBuilder line = new StringBuilder();
        int character;
        while ((character = stdout.read()) != -1) {
            if (character == '\n') {
                return line.toString();
            }
            line.append((char) character);
        }
        throw new IOException("git cat-file process closed its output unexpectedly");
    }

    @Override
    public void close() {
        process.destroy();
    }
}