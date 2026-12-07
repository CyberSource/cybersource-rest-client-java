package Invokers;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Properties;

import javax.net.ssl.KeyManager;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import com.cybersource.authsdk.core.ConfigException;
import com.cybersource.authsdk.core.MerchantConfig;
import com.cybersource.authsdk.util.GlobalLabelParameters;

import okhttp3.OkHttpClient;

/**
 * Covers the issue #4209 fix: the client certificate is parsed once per distinct certificate and
 * memoised in {@link ClientCertificateCache}, a rotated certificate is detected (never silently
 * ignored), and a parse failure is surfaced rather than swallowed. Also verifies that
 * {@link HttpClientFactory} issues a fresh {@link OkHttpClient} after a rotation.
 *
 * <p>The tests need a real PKCS#12 keystore, generated with the JDK {@code keytool}; if that tool
 * is unavailable the certificate-parsing tests are skipped rather than failed.
 */
public class ClientCertificateCacheTest {

    private static final String STORE_PASS = "changeit";

    private File certDir;

    @Before
    public void setUp() throws IOException {
        certDir = Files.createTempDirectory("clientcert-cache-test").toFile();
        certDir.deleteOnExit();
    }

    @Test
    public void contentFingerprintIsStableUntilTheCertificateRotates() throws Exception {
        File cert = new File(certDir, "cert.p12");
        Files.write(cert.toPath(), new byte[] { 1, 2, 3 });
        MerchantConfig config = newClientCertConfig(cert);

        String before = ClientCertificateCache.contentFingerprint(config);
        assertTrue("an unchanged file must yield a stable fingerprint",
                before.equals(ClientCertificateCache.contentFingerprint(config)));

        // Rotate: replace the file with different-length content (guarantees a new fingerprint).
        Files.write(cert.toPath(), new byte[] { 9, 8, 7, 6, 5 });

        String after = ClientCertificateCache.contentFingerprint(config);
        assertNotEquals("a rotated certificate must change the fingerprint", before, after);
    }

    @Test
    public void getKeyManagersMemoisesParsedCertificate() throws Exception {
        File cert = new File(certDir, "memoise.p12");
        Assume.assumeTrue("keytool required to generate a PKCS#12 keystore", generateP12(cert));
        MerchantConfig config = newClientCertConfig(cert);

        KeyManager[] first = ClientCertificateCache.getKeyManagers(config);
        KeyManager[] second = ClientCertificateCache.getKeyManagers(config);

        assertSame("an unchanged certificate must be parsed once and reused", first, second);
    }

    @Test
    public void getKeyManagersReparsesAfterRotation() throws Exception {
        File cert = new File(certDir, "rotate.p12");
        Assume.assumeTrue("keytool required to generate a PKCS#12 keystore", generateP12(cert));
        MerchantConfig config = newClientCertConfig(cert);

        KeyManager[] before = ClientCertificateCache.getKeyManagers(config);

        // Rotate in place with a brand-new keypair and a distinct modified time.
        assertTrue(cert.delete());
        Assume.assumeTrue(generateP12(cert));
        cert.setLastModified(cert.lastModified() + 5000L);

        KeyManager[] after = ClientCertificateCache.getKeyManagers(config);

        assertNotSame("a rotated certificate must be re-parsed, not served from cache", before, after);
    }

    @Test
    public void getKeyManagersSurfacesMissingCertificateFile() throws Exception {
        MerchantConfig config = newClientCertConfig(new File(certDir, "does-not-exist.p12"));
        try {
            ClientCertificateCache.getKeyManagers(config);
            fail("a missing certificate file must surface an IOException, not be swallowed");
        } catch (IOException expected) {
            // The checked failure is propagated out of the cache instead of being hidden.
        }
    }

    @Test
    public void httpClientFactoryIssuesNewClientAfterRotation() throws Exception {
        File cert = new File(certDir, "client.p12");
        Files.write(cert.toPath(), new byte[] { 1, 2, 3 });
        MerchantConfig config = newClientCertConfig(cert);

        OkHttpClient first = HttpClientFactory.getHttpClient(config, new HttpClientFactoryAdditionalSettings());
        OkHttpClient cached = HttpClientFactory.getHttpClient(config, new HttpClientFactoryAdditionalSettings());
        assertSame("identical configuration must reuse the cached client", first, cached);

        // Rotate the certificate file in place (different length guarantees a new fingerprint).
        Files.write(cert.toPath(), new byte[] { 4, 5, 6, 7 });

        OkHttpClient afterRotation = HttpClientFactory.getHttpClient(config, new HttpClientFactoryAdditionalSettings());
        assertNotSame("a rotated certificate must produce a fresh client", first, afterRotation);
    }

    private MerchantConfig newClientCertConfig(File certFile) throws ConfigException {
        Properties props = new Properties();
        props.setProperty("merchantID", "testrest");
        props.setProperty("runEnvironment", "apitest.cybersource.com");
        props.setProperty("authenticationType", "http_signature");
        props.setProperty("merchantKeyId", "00000000-0000-0000-0000-000000000000");
        props.setProperty("merchantsecretKey", "cnVuLXRlc3Qtc2VjcmV0LWtleS12YWx1ZQ==");
        props.setProperty("userDefinedConnectionTimeout", GlobalLabelParameters.DEFAULT_MAX_CONNECT_TIMEOUT_IN_SECONDS);
        props.setProperty("userDefinedReadTimeout", GlobalLabelParameters.DEFAULT_MAX_READ_TIMEOUT_IN_SECONDS);
        props.setProperty("userDefinedWriteTimeout", GlobalLabelParameters.DEFAULT_MAX_WRITE_TIMEOUT_IN_SECONDS);
        props.setProperty("userDefinedKeepAliveDuration", GlobalLabelParameters.DEFAULT_MAX_KEEP_ALIVE_DURATION_IN_SECONDS);
        props.setProperty("userDefinedMaxIdleConnections", GlobalLabelParameters.DEFAULT_MAX_IDLE_CONNECTIONS);
        props.setProperty("enableClientCert", "true");
        props.setProperty("clientCertDirectory", certFile.getParent() + File.separator);
        props.setProperty("clientCertFile", certFile.getName());
        props.setProperty("clientCertPassword", STORE_PASS);
        return new MerchantConfig(props);
    }

    /** Generates a self-signed PKCS#12 keystore at {@code target} using the JDK keytool. */
    private boolean generateP12(File target) throws Exception {
        String javaHome = System.getProperty("java.home");
        File keytool = new File(javaHome, "bin" + File.separator + (isWindows() ? "keytool.exe" : "keytool"));
        if (!keytool.isFile()) {
            return false;
        }
        Process process = new ProcessBuilder(
                keytool.getAbsolutePath(),
                "-genkeypair",
                "-alias", "clientcert",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-dname", "CN=resilience-test",
                "-validity", "1",
                "-storetype", "PKCS12",
                "-keystore", target.getAbsolutePath(),
                "-storepass", STORE_PASS,
                "-keypass", STORE_PASS)
                .redirectErrorStream(true)
                .start();
        drain(process.getInputStream());
        return process.waitFor() == 0 && target.isFile();
    }

    private static void drain(InputStream in) throws IOException {
        byte[] buffer = new byte[4096];
        while (in.read(buffer) != -1) {
            // Discard keytool output; draining prevents the process blocking on a full pipe.
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private static void assertNotEquals(String message, Object unexpected, Object actual) {
        if (unexpected == null ? actual == null : unexpected.equals(actual)) {
            fail(message);
        }
    }
}
