// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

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

    private LegacyGitBlobDigests(Path legacyRoot) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(
            "git", "-C", legacyRoot.toAbsolutePath().normalize().toString(),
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
     * @throws IllegalStateException if the pinned blob does not exist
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
            throw new IllegalStateException(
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
