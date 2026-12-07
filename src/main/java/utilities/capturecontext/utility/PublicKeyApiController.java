package utilities.capturecontext.utility;

import com.cybersource.authsdk.util.jwt.JWTUtility;
import com.cybersource.authsdk.util.jwt.exceptions.InvalidJwkException;
import com.nimbusds.jose.JOSEException;
import Invokers.HttpTimeoutDefaults;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.net.URL;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.util.concurrent.TimeUnit;

public class PublicKeyApiController {
    public static RSAPublicKey fetchPublicKey(String kid, String runEnvironment)
            throws IOException, ParseException, JOSEException, InvalidJwkException {
        URL url = new URL("https://" + runEnvironment + "/flex/v2/public-keys/" + kid);

        Request request = new Request.Builder().url(url).build();

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(HttpTimeoutDefaults.PUBLIC_KEY_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(HttpTimeoutDefaults.PUBLIC_KEY_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(HttpTimeoutDefaults.PUBLIC_KEY_WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .callTimeout(HttpTimeoutDefaults.PUBLIC_KEY_CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build();

        Call call = client.newCall(request);

        String jwkJsonString;

        try (Response response = call.execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Failed to fetch public key for kid " + kid + ": HTTP " + response.code());
            }
            jwkJsonString = response.body().string();
        }

        return JWTUtility.getRSAPublicKeyFromJwk(jwkJsonString);
    }
}
