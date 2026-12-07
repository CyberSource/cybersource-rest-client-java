package Invokers;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import com.cybersource.authsdk.core.MerchantConfig;

/**
 * Caches the {@link KeyManager}s derived from a merchant's client certificate so the PKCS#12
 * keystore is read from disk and decoded <em>once per distinct certificate</em> rather than on
 * every API call (see resilience finding #4209).
 *
 * <p>Parsing a PKCS#12 file performs password-based key derivation and an RSA private-key decode -
 * single-digit to tens of milliseconds of CPU - which previously ran inside
 * {@code ApiClient.buildCall()} for every request and was then discarded by the
 * {@link HttpClientFactory} client cache. The parsed {@code KeyManager[]} is memoised here in the
 * same bounded {@link TimedCache} the SDK already uses for HTTP clients: idle entries expire and
 * the total is capped, so a rotated or short-lived certificate never accumulates unbounded state.
 *
 * <p>The cache key folds in a cheap content fingerprint (file last-modified time and length) so a
 * genuinely rotated certificate at the same path and password re-parses instead of serving stale
 * key material. The same {@link #contentFingerprint(MerchantConfig)} is folded into
 * {@code HttpClientFactory.sslFingerprint} so a rotation also produces a fresh {@code OkHttpClient}
 * rather than silently reusing the one built with the previous certificate.
 */
final class ClientCertificateCache {

    /** Idle duration after which an unused parsed certificate is evicted. */
    private static final long IDLE_TIMEOUT_MINUTES = 30L;

    /** Maximum number of distinct certificates retained before LRU eviction. */
    private static final int MAX_CACHED_CERTS = 50;

    private static final TimedCache<String, KeyManager[]> CACHE = new TimedCache<>(
            IDLE_TIMEOUT_MINUTES, TimeUnit.MINUTES, MAX_CACHED_CERTS, null);

    private ClientCertificateCache() {
        // Utility class; not instantiable.
    }

    /**
     * A cheap, stable fingerprint of the configured certificate file - its absolute path plus the
     * last-modified time and length reported by the filesystem. Stat only, no file read, so it is
     * safe to compute on every call. Changes when the certificate is rotated in place, which is
     * what lets both this cache and the client cache notice a new certificate.
     *
     * @return the fingerprint, or {@code null} if the configured path cannot be resolved
     */
    static String contentFingerprint(MerchantConfig merchantConfig) {
        try {
            File certFile = new File(merchantConfig.getClientCertDirectory(), merchantConfig.getClientCertFile());
            return certFile.getAbsolutePath() + "|" + certFile.lastModified() + "|" + certFile.length();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Returns the {@code KeyManager[]} for the merchant's client certificate, parsing and caching
     * it on first use (or after a rotation) and returning the memoised array thereafter. The same
     * array instance is returned for an unchanged certificate, so callers can compare by reference
     * to decide whether dependent SSL material needs rebuilding.
     *
     * @throws GeneralSecurityException if the keystore or key cannot be initialised
     * @throws IOException              if the certificate file cannot be read or decoded
     */
    static KeyManager[] getKeyManagers(MerchantConfig merchantConfig)
            throws GeneralSecurityException, IOException {
        String key = merchantConfig.getClientCertDirectory()
                + "|" + merchantConfig.getClientCertFile()
                + "|" + Objects.hashCode(merchantConfig.getClientCertPassword())
                + "|" + contentFingerprint(merchantConfig);
        try {
            return CACHE.get(key, k -> {
                try {
                    return parseKeyManagers(merchantConfig);
                } catch (GeneralSecurityException | IOException e) {
                    throw new CertificateParseException(e);
                }
            });
        } catch (CertificateParseException wrapper) {
            Throwable cause = wrapper.getCause();
            if (cause instanceof GeneralSecurityException) {
                throw (GeneralSecurityException) cause;
            }
            if (cause instanceof IOException) {
                throw (IOException) cause;
            }
            throw new IllegalStateException(cause);
        }
    }

    private static KeyManager[] parseKeyManagers(MerchantConfig merchantConfig)
            throws GeneralSecurityException, IOException {
        KeyStore merchantKeyStore = KeyStore.getInstance("PKCS12", new BouncyCastleProvider());
        try (FileInputStream file = new FileInputStream(
                new File(merchantConfig.getClientCertDirectory(), merchantConfig.getClientCertFile()))) {
            merchantKeyStore.load(file, merchantConfig.getClientCertPassword().toCharArray());
        }

        KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keyManagerFactory.init(merchantKeyStore, merchantConfig.getClientCertPassword().toCharArray());
        return keyManagerFactory.getKeyManagers();
    }

    /** Unchecked carrier used to tunnel the checked parse failures out of the cache mapping function. */
    private static final class CertificateParseException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        CertificateParseException(Throwable cause) {
            super(cause);
        }
    }
}
