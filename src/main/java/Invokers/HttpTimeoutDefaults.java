package Invokers;

/**
 * Single source of truth for the SDK's HTTP resilience defaults - read/connect/write and total
 * call timeouts plus the concurrency (bulkhead) caps. All values are in seconds unless noted.
 *
 * <p>Grouped by call path so each site references the same named value instead of a scattered
 * literal: the pooled REST API client, the Flex public-key fetch, and the mutual-TLS batch upload.
 */
public final class HttpTimeoutDefaults {

    private HttpTimeoutDefaults() {
        // Constants holder; not instantiable.
    }

    /* ---- Pooled REST API client (HttpClientFactory) ---- */

    /** Fallbacks applied when a configured timeout is non-positive - OkHttp reads 0 as "no timeout". */
    public static final long API_FALLBACK_CONNECT_TIMEOUT_SECONDS = 5L;
    public static final long API_FALLBACK_READ_TIMEOUT_SECONDS = 60L;
    public static final long API_FALLBACK_WRITE_TIMEOUT_SECONDS = 60L;

    /** Payment-sized ceilings so a single call can never pin a caller thread for minutes. */
    public static final long API_MAX_CONNECT_TIMEOUT_SECONDS = 30L;
    public static final long API_MAX_READ_TIMEOUT_SECONDS = 120L;
    public static final long API_MAX_WRITE_TIMEOUT_SECONDS = 120L;

    /** Bulkhead: caps the SDK's own concurrent in-flight calls so saturation stays bounded. */
    public static final int API_MAX_CONCURRENT_REQUESTS = 64;
    public static final int API_MAX_CONCURRENT_REQUESTS_PER_HOST = 16;

    /* ---- Flex public-key fetch (PublicKeyApiController) ---- */

    public static final long PUBLIC_KEY_CONNECT_TIMEOUT_SECONDS = 5L;
    public static final long PUBLIC_KEY_READ_TIMEOUT_SECONDS = 60L;
    public static final long PUBLIC_KEY_WRITE_TIMEOUT_SECONDS = 60L;
    public static final long PUBLIC_KEY_CALL_TIMEOUT_SECONDS = 125L;

    /* ---- Mutual-TLS batch upload (MutualAuthUploadUtility) ---- */

    public static final long UPLOAD_CONNECT_TIMEOUT_SECONDS = 10L;
    public static final long UPLOAD_READ_TIMEOUT_SECONDS = 120L;
    public static final long UPLOAD_WRITE_TIMEOUT_SECONDS = 120L;
    public static final long UPLOAD_CALL_TIMEOUT_SECONDS = 300L;
}
