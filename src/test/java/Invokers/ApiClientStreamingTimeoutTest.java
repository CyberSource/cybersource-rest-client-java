package Invokers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.net.InetAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

public class ApiClientStreamingTimeoutTest {

    private MockWebServer server;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start(InetAddress.getByName("127.0.0.1"), 0);
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    public void streamingExecuteCanReadPastTotalCallTimeout() throws Exception {
        server.enqueue(delayedBody());

        ApiClient apiClient = new ApiClient();
        ApiResponse<InputStream> response = apiClient.execute(newCall(), (Type) null);

        try (InputStream stream = response.getData()) {
            assertEquals("stream-data", readString(stream));
        }
    }

    @Test
    public void streamingExecuteAsyncCanReadPastTotalCallTimeout() throws Exception {
        server.enqueue(delayedBody());

        CountDownLatch completed = new CountDownLatch(1);
        AtomicReference<String> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        ApiCallback<InputStream> callback = new ApiCallback<InputStream>() {
            @Override
            public void onFailure(ApiException e, int statusCode, Map<String, List<String>> headers) {
                failure.set(e);
                completed.countDown();
            }

            @Override
            public void onSuccess(InputStream stream, int statusCode, Map<String, List<String>> headers) {
                try (InputStream input = stream) {
                    result.set(readString(input));
                } catch (IOException e) {
                    failure.set(e);
                } finally {
                    completed.countDown();
                }
            }

            @Override
            public void onUploadProgress(long bytesWritten, long contentLength, boolean done) {
            }

            @Override
            public void onDownloadProgress(long bytesRead, long contentLength, boolean done) {
            }
        };

        new ApiClient().executeAsync(newCall(), (Type) null, callback);

        assertTrue(completed.await(5, TimeUnit.SECONDS));
        assertNull(failure.get());
        assertEquals("stream-data", result.get());
    }

    @Test
    public void nonStreamingExecuteStillHonorsTotalCallTimeout() throws Exception {
        server.enqueue(delayedBody());

        try {
            new ApiClient().execute(newCall(), String.class);
            fail("Expected the regular response to hit the total call timeout");
        } catch (ApiException expected) {
            assertNotNull(expected.getCause());
        }
    }

    private Call newCall() {
        OkHttpClient client = new OkHttpClient.Builder()
                .callTimeout(100, TimeUnit.MILLISECONDS)
                .readTimeout(2, TimeUnit.SECONDS)
                .build();
        Request request = new Request.Builder().url(server.url("/stream")).build();
        return client.newCall(request);
    }

    private static MockResponse delayedBody() {
        return new MockResponse()
                .setBody("stream-data")
                .setBodyDelay(500, TimeUnit.MILLISECONDS);
    }

    private static String readString(InputStream stream) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[128];
        int count;
        while ((count = stream.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
        return output.toString("UTF-8");
    }
}
