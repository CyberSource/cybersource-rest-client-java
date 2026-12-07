package utilities.Extensibility;

import Model.CreateAdhocReportRequest;
import Invokers.ApiClient;
import Invokers.JSON;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import org.junit.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ModelExtensionsTest {
    private static final Gson GSON = new GsonBuilder()
        .registerTypeAdapterFactory(new ModelExtensionsTypeAdapterFactory())
        .create();

    private static class FakeModel extends ModelExtensions {
        @SerializedName("amount")
        private Integer amount;

        @SerializedName("apiKey")
        private String apiKey;
    }

    @Test
    public void preservesUnknownFieldsDuringReadAndWrite() {
        FakeModel model = GSON.fromJson("{\"amount\":10,\"futureField\":\"value\"}",
            FakeModel.class);

        assertEquals(Integer.valueOf(10), model.getExtraField("amount", Integer.class));
        assertEquals("value", model.getExtraField("futureField", String.class));
        assertEquals("{\"amount\":10,\"futureField\":\"value\"}", GSON.toJson(model));
    }

    @Test
    public void setExtraFieldWritesThroughOrStoresAnOverride() {
        FakeModel model = new FakeModel();
        model.setExtraField("AMOUNT", 12);
        assertEquals(Integer.valueOf(12), model.amount);

        FakeModel override = new FakeModel();
        override.setExtraField("amount", "twelve");
        assertEquals("twelve", override.getExtraField("amount", String.class));
        assertEquals("{\"amount\":\"twelve\"}", GSON.toJson(override));
    }

    @Test
    public void detectsConflictsWhenTypedValueIsAssignedAfterOverride() {
        FakeModel model = new FakeModel();
        model.setExtraField("amount", "12");
        model.amount = 12;

        try {
            GSON.toJson(model);
            fail("Expected conflicting values to fail serialization");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("Conflicting values"));
        }
    }

    @Test
    public void extraFieldsParticipateInEqualityAndAreMaskedInDiagnostics() {
        FakeModel first = new FakeModel();
        FakeModel second = new FakeModel();
        first.setExtraField("futureField", "value");
        second.setExtraField("futureField", "value");
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());

        first.setExtraField("access_token", "secret-value");
        assertNotEquals(first, second);
        assertFalse(first.toString().contains("secret-value"));
        assertTrue(first.toDebugStringExtraFields().contains("secret-value"));
    }

    @Test
    public void tryGetExtraFieldDistinguishesMissingValues() {
        FakeModel model = new FakeModel();
        model.setExtraField("futureField", "value");

        Optional<String> value = model.tryGetExtraField("futureField", String.class);
        assertTrue(value.isPresent());
        assertEquals("value", value.get());
        assertFalse(model.tryGetExtraField("missing", String.class).isPresent());
    }

    @Test
    public void tryGetExtraFieldReportsPresentNullSeparately() {
        FakeModel model = GSON.fromJson("{\"explicitNull\":null}", FakeModel.class);
        AtomicReference<String> value = new AtomicReference<String>("not-set");

        assertTrue(model.tryGetExtraField("explicitNull", String.class, value::set));
        assertEquals(null, value.get());
        assertFalse(model.tryGetExtraField("missing", String.class, value::set));
        assertEquals(null, value.get());
    }

    @Test
    public void generatedModelsIncludeSemanticExtraFieldEqualityAndMaskedDiagnostics() {
        assertEquals(java.util.Objects.hash(
                (Object) null, null, null, null, null, null, null, null, null, null, null),
            new CreateAdhocReportRequest().hashCode());

        CreateAdhocReportRequest first = GSON.fromJson(
            "{\"organizationId\":\"orgId\",\"future\":{\"b\":2,\"a\":1.0}}",
            CreateAdhocReportRequest.class);
        CreateAdhocReportRequest second = GSON.fromJson(
            "{\"future\":{\"a\":1,\"b\":2.0},\"organizationId\":\"orgId\"}",
            CreateAdhocReportRequest.class);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertTrue(first.toString().contains("future"));
        assertFalse(first.toString().contains("token"));
    }

    @Test
    public void sdkJsonRegistersExtensionDataAdapterForGeneratedModels() {
        JSON json = new JSON(new ApiClient());
        json.setGson(new GsonBuilder().create());
        CreateAdhocReportRequest model = json.deserialize(
            "{\"organizationId\":\"orgId\",\"futureField\":true}",
            CreateAdhocReportRequest.class);

        assertEquals(Boolean.TRUE, model.getExtraField("futureField", Boolean.class));
        assertTrue(json.serialize(model).contains("\"futureField\":true"));
    }
}
