package Invokers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.lang.reflect.Method;
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.concurrent.CopyOnWriteArrayList;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.junit.Test;

public class ApiClientCertificateExpiryTest {

    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;
    private static final long NOW_MILLIS = 1_800_000_000_000L;

    @Test
    public void classifiesExpiredCertificate() {
        assertEquals(ApiClient.CertificateExpiryStatus.EXPIRED,
                ApiClient.classifyCertificateExpiry(new Date(NOW_MILLIS - 1), NOW_MILLIS));
    }

    @Test
    public void classifiesCertificateExpiringWithinNinetyDays() {
        assertEquals(ApiClient.CertificateExpiryStatus.EXPIRING_SOON,
                ApiClient.classifyCertificateExpiry(new Date(NOW_MILLIS + 89 * DAY_MILLIS), NOW_MILLIS));
    }

    @Test
    public void keepsCertificateAtNinetyDayBoundaryOutsideWarningWindow() {
        assertEquals(ApiClient.CertificateExpiryStatus.VALID,
                ApiClient.classifyCertificateExpiry(new Date(NOW_MILLIS + 90 * DAY_MILLIS), NOW_MILLIS));
    }

    @Test
    public void classifiesCertificateBeyondWarningWindowAsValid() {
        assertEquals(ApiClient.CertificateExpiryStatus.VALID,
                ApiClient.classifyCertificateExpiry(new Date(NOW_MILLIS + 91 * DAY_MILLIS), NOW_MILLIS));
    }

    @Test
    public void scansKeyCertificatesAndLogsExpiryOnceAtTheCorrectLevel() throws Exception {
        long nowMillis = System.currentTimeMillis();
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        KeyPair keyPair = keyPairGenerator.generateKeyPair();
        char[] password = "test-password".toCharArray();

        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, password);
        keyStore.setKeyEntry("expiry-test-expired", keyPair.getPrivate(), password,
                new Certificate[] { createCertificate(keyPair, BigInteger.ONE, new Date(nowMillis - 1000)) });
        keyStore.setKeyEntry("expiry-test-expiring", keyPair.getPrivate(), password,
            new Certificate[] { createCertificate(keyPair, BigInteger.valueOf(2),
                        new Date(nowMillis + 30 * DAY_MILLIS)) });
        keyStore.setKeyEntry("expiry-test-valid", keyPair.getPrivate(), password,
                new Certificate[] { createCertificate(keyPair, BigInteger.valueOf(3),
                        new Date(nowMillis + 91 * DAY_MILLIS)) });

        CapturingAppender appender = new CapturingAppender();
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        Configuration configuration = context.getConfiguration();
        LoggerConfig loggerConfig = configuration.getLoggerConfig(ApiClient.class.getName());
        Level originalLevel = loggerConfig.getLevel();
        appender.start();
        loggerConfig.setLevel(Level.ALL);
        loggerConfig.addAppender(appender, Level.ALL, null);
        context.updateLoggers();

        try {
            ApiClient apiClient = new ApiClient();
            logClientCertificateExpiry(apiClient, keyStore);
            logClientCertificateExpiry(apiClient, keyStore);

            assertEquals(2, appender.events.size());
            assertLogEvent(appender, "expiry-test-expired", Level.ERROR);
            assertLogEvent(appender, "expiry-test-expiring", Level.WARN);
        } finally {
            loggerConfig.removeAppender(appender.getName());
            loggerConfig.setLevel(originalLevel);
            context.updateLoggers();
            appender.stop();
        }
    }

    private static X509Certificate createCertificate(KeyPair keyPair, BigInteger serialNumber, Date notAfter)
            throws Exception {
        X500Name subject = new X500Name("CN=expiry-test");
        Date notBefore = new Date(notAfter.getTime() - 365 * DAY_MILLIS);
        JcaX509v3CertificateBuilder certificateBuilder = new JcaX509v3CertificateBuilder(
                subject, serialNumber, notBefore, notAfter, subject, keyPair.getPublic());
        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA").build(keyPair.getPrivate());
        return new JcaX509CertificateConverter().getCertificate(certificateBuilder.build(signer));
    }

    private static void logClientCertificateExpiry(ApiClient apiClient, KeyStore keyStore) throws Exception {
        Method method = ApiClient.class.getDeclaredMethod("logClientCertificateExpiry", KeyStore.class);
        method.setAccessible(true);
        method.invoke(apiClient, keyStore);
    }

    private static void assertLogEvent(CapturingAppender appender, String alias, Level expectedLevel) {
        for (LogEvent event : appender.events) {
            if (event.getMessage().getFormattedMessage().contains(alias)) {
                assertEquals(expectedLevel, event.getLevel());
                return;
            }
        }
        fail("Expected a log event for alias " + alias);
    }

    private static class CapturingAppender extends AbstractAppender {

        private final CopyOnWriteArrayList<LogEvent> events = new CopyOnWriteArrayList<>();

        private CapturingAppender() {
            super("certificate-expiry-test-appender", null, null, true);
        }

        @Override
        public void append(LogEvent event) {
            String message = event.getMessage().getFormattedMessage();
            if (message.startsWith("Client certificate with alias")) {
                events.add(event.toImmutable());
            }
        }
    }
}