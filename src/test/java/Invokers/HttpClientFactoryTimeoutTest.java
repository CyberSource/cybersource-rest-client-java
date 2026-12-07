package Invokers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Properties;

import org.junit.Test;

import com.cybersource.authsdk.core.ConfigException;
import com.cybersource.authsdk.core.MerchantConfig;

import okhttp3.OkHttpClient;

/**
 * Verifies the resilience controls added to {@link HttpClientFactory}: per-phase timeout
 * validation/clamping (issue 4194), a total {@code callTimeout} cap (issue 4195), and a bounded
 * dispatcher bulkhead (issue 4229).
 *
 * <p>The dependency's {@link MerchantConfig} floors any configured timeout up to its own default, so
 * a subclass is used to feed the factory exact per-phase values (including zero/negative/oversized)
 * that the property path would otherwise rewrite.
 */
public class HttpClientFactoryTimeoutTest {

    private static Properties baseProps() {
        Properties props = new Properties();
        props.setProperty("merchantID", "testrest");
        props.setProperty("runEnvironment", "apitest.cybersource.com");
        props.setProperty("authenticationType", "http_signature");
        props.setProperty("merchantKeyId", "00000000-0000-0000-0000-000000000000");
        props.setProperty("merchantsecretKey", "cnVuLXRlc3Qtc2VjcmV0LWtleS12YWx1ZQ=="); // base64 dummy
        return props;
    }

    /** MerchantConfig whose per-phase timeout getters return exactly the supplied seconds. */
    private static final class FixedTimeoutMerchantConfig extends MerchantConfig {
        private final int connect;
        private final int read;
        private final int write;

        FixedTimeoutMerchantConfig(int connect, int read, int write) throws ConfigException {
            super(baseProps());
            this.connect = connect;
            this.read = read;
            this.write = write;
        }

        @Override
        public int getUserDefinedConnectionTimeout() {
            return connect;
        }

        @Override
        public int getUserDefinedReadTimeout() {
            return read;
        }

        @Override
        public int getUserDefinedWriteTimeout() {
            return write;
        }
    }

    private static long toSeconds(int millis) {
        return millis / 1000L;
    }

    /** 4195 + 4229: callTimeout equals the sum of the per-phase timeouts and the dispatcher is bounded. */
    @Test
    public void callTimeoutIsSumOfPhasesAndDispatcherIsBounded() throws ConfigException {
        OkHttpClient client = HttpClientFactory.getHttpClient(new FixedTimeoutMerchantConfig(10, 20, 30), null);

        assertEquals(10_000, client.connectTimeoutMillis());
        assertEquals(20_000, client.readTimeoutMillis());
        assertEquals(30_000, client.writeTimeoutMillis());
        assertEquals(
                client.connectTimeoutMillis() + client.readTimeoutMillis() + client.writeTimeoutMillis(),
                client.callTimeoutMillis());

        assertEquals(HttpTimeoutDefaults.API_MAX_CONCURRENT_REQUESTS, client.dispatcher().getMaxRequests());
        assertEquals(HttpTimeoutDefaults.API_MAX_CONCURRENT_REQUESTS_PER_HOST, client.dispatcher().getMaxRequestsPerHost());
    }

    /** 4194: zero/negative timeouts (OkHttp reads 0 as "no timeout") fall back to bounded defaults. */
    @Test
    public void nonPositiveTimeoutsFallBackToBoundedDefaults() throws ConfigException {
        OkHttpClient client = HttpClientFactory.getHttpClient(new FixedTimeoutMerchantConfig(0, 0, -5), null);

        assertEquals(HttpTimeoutDefaults.API_FALLBACK_CONNECT_TIMEOUT_SECONDS, toSeconds(client.connectTimeoutMillis()));
        assertEquals(HttpTimeoutDefaults.API_FALLBACK_READ_TIMEOUT_SECONDS, toSeconds(client.readTimeoutMillis()));
        assertEquals(HttpTimeoutDefaults.API_FALLBACK_WRITE_TIMEOUT_SECONDS, toSeconds(client.writeTimeoutMillis()));

        assertTrue("connect timeout must not be infinite", client.connectTimeoutMillis() > 0);
        assertTrue("read timeout must not be infinite", client.readTimeoutMillis() > 0);
        assertTrue("write timeout must not be infinite", client.writeTimeoutMillis() > 0);
        assertTrue("call timeout must not be infinite", client.callTimeoutMillis() > 0);
    }

    /** 4194: oversized timeouts are clamped down to the payment-sized ceiling. */
    @Test
    public void oversizedTimeoutsAreClampedToCeiling() throws ConfigException {
        OkHttpClient client = HttpClientFactory.getHttpClient(new FixedTimeoutMerchantConfig(999, 999, 999), null);

        assertEquals(HttpTimeoutDefaults.API_MAX_CONNECT_TIMEOUT_SECONDS, toSeconds(client.connectTimeoutMillis()));
        assertEquals(HttpTimeoutDefaults.API_MAX_READ_TIMEOUT_SECONDS, toSeconds(client.readTimeoutMillis()));
        assertEquals(HttpTimeoutDefaults.API_MAX_WRITE_TIMEOUT_SECONDS, toSeconds(client.writeTimeoutMillis()));
    }

    /** A value inside the allowed band is applied unchanged. */
    @Test
    public void inRangeTimeoutsArePreserved() throws ConfigException {
        OkHttpClient client = HttpClientFactory.getHttpClient(new FixedTimeoutMerchantConfig(15, 90, 90), null);

        assertEquals(15_000, client.connectTimeoutMillis());
        assertEquals(90_000, client.readTimeoutMillis());
        assertEquals(90_000, client.writeTimeoutMillis());
    }
}
