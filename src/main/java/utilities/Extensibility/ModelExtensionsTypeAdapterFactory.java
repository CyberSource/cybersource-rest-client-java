package utilities.Extensibility;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.Map;

/**
 * Gson adapter that preserves unknown model fields and merges them on output.
 */
public final class ModelExtensionsTypeAdapterFactory implements TypeAdapterFactory {
    @Override
    public <T> TypeAdapter<T> create(final Gson gson, final TypeToken<T> type) {
        if (!ModelExtensions.class.isAssignableFrom(type.getRawType())) {
            return null;
        }
        final TypeAdapter<T> delegate = gson.getDelegateAdapter(this, type);
        final TypeAdapter<JsonElement> jsonAdapter = gson.getAdapter(JsonElement.class);
        return new TypeAdapter<T>() {
            @Override
            public void write(JsonWriter out, T value) throws IOException {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                JsonElement tree = delegate.toJsonTree(value);
                if (!tree.isJsonObject()) {
                    jsonAdapter.write(out, tree);
                    return;
                }
                ModelExtensions model = (ModelExtensions) value;
                JsonObject jsonObject = tree.getAsJsonObject();
                if (model.getExtensionData() != null) {
                    for (Map.Entry<String, JsonElement> entry
                        : model.getExtensionData().entrySet()) {
                        Field field = ModelExtensions.getFieldMap(value.getClass())
                            .get(ModelExtensions.key(entry.getKey()));
                        String name = field == null
                            ? entry.getKey() : ModelExtensions.getJsonName(field);
                        if (field != null && model.getFieldValue(field) != null
                            && !entry.getValue().isJsonNull()) {
                            throw new IllegalStateException("Conflicting values for JSON field '"
                                + name + "': it is set both as a typed property and via "
                                + "setExtraField. Provide only one.");
                        }
                        if (field != null && model.getFieldValue(field) != null
                            && entry.getValue().isJsonNull()) {
                            continue;
                        }
                        jsonObject.add(name, entry.getValue());
                    }
                }
                jsonAdapter.write(out, jsonObject);
            }

            @Override
            public T read(JsonReader in) throws IOException {
                JsonElement tree = jsonAdapter.read(in);
                if (tree == null || tree.isJsonNull()) {
                    return null;
                }
                if (!tree.isJsonObject()) {
                    throw new JsonParseException("Expected a JSON object for "
                        + type.getRawType().getName());
                }
                JsonObject jsonObject = tree.getAsJsonObject();
                T value = delegate.fromJsonTree(ModelExtensions.normalizeMappedFieldNames(
                    type.getRawType(), jsonObject));
                ((ModelExtensions) value).captureExtraFields(jsonObject);
                return value;
            }
        }.nullSafe();
    }
}
