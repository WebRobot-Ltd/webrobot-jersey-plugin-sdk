package eu.webrobot.plugin.jersey;

import java.io.InputStream;
import java.util.List;

/** Facade over the platform's object storage (MinIO/S3). */
public interface StorageService {

    /** Upload bytes to the given path. */
    void upload(String path, byte[] data, String contentType);

    /** Upload a stream to the given path. Caller is responsible for closing the stream. */
    void upload(String path, InputStream stream, long size, String contentType);

    /** Download the content of the given path. */
    byte[] download(String path);

    /** Returns true if an object exists at the given path. */
    boolean exists(String path);

    /** Delete the object at the given path. */
    void delete(String path);

    /** List all object paths under the given prefix. */
    List<String> list(String prefix);

    /** Returns a pre-signed URL valid for {@code expirySeconds} seconds. */
    String presignedUrl(String path, int expirySeconds);
}
