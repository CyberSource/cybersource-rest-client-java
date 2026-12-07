package utilities.Extensibility;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Base class for generated models that preserves JSON fields not present in the
 * generated schema.
 */
public abstract class ModelExtensions {
    private static final Pattern SENSITIVE_FIELD_PATTERN = Pattern.compile(
        "^(password|apiKey|accessToken|refreshToken|clientSecret|secret|secretKey"
        + "|passphrase|privateKey|authToken|bearerToken|idToken"
        + "|sharedSecret|webhookSecret|keyPassword|encryptionKey|signingKey"
        + "|cardNumber|pan|cvv|cvn|cvv2|securityCode|pin|accountNumber"
        + "|number|expirationMonth|expirationYear|ssn|taxId)$",
        Pattern.CASE_INSENSITIVE);
    private static final Map<Class<?>, Map<String, Field>> FIELD_MAPS =
        new ConcurrentHashMap<Class<?>, Map<String, Field>>();
    private static volatile Gson serializerGson = createDefaultGson();
    private static volatile Gson deserializerGson = createDefaultGson();

    private transient Map<String, JsonElement> extensionData;

    protected ModelExtensions() {
    }

    Map<String, JsonElement> getExtensionData() {
        return extensionData;
    }

    /**
     * Sets an extra field by its JSON name. Matching generated fields are updated
     * when the value has a compatible type; otherwise the JSON value is retained
     * as an override.
     */
    public void setExtraField(String jsonPropertyName, Object value) {
        requireName(jsonPropertyName);
        Field field = getFieldMap(getClass()).get(key(jsonPropertyName));
        if (field == null) {
            if (value == null) {
                if (extensionData != null) {
                    extensionData.remove(jsonPropertyName);
                }
                return;
            }
            putExtraField(jsonPropertyName, serializerGson.toJsonTree(value));
            return;
        }

        String canonicalName = getJsonName(field);
        Object currentValue = getFieldValue(field);
        if (currentValue != null) {
            throw new IllegalStateException("'" + canonicalName
                + "' is already set on the model and cannot be set again via setExtraField.");
        }
        if (value == null) {
            if (!field.getType().isPrimitive()) {
                setFieldValue(field, null);
            }
            removeExtraField(canonicalName);
            return;
        }
        if (isAssignable(field.getType(), value.getClass())) {
            setFieldValue(field, value);
            removeExtraField(canonicalName);
            return;
        }
        putExtraField(canonicalName, serializerGson.toJsonTree(value));
    }

    /**
     * Gets an extra field or generated field by JSON name and converts it to the
     * requested Java type. Returns {@code null} when the field is absent.
     */
    public <T> T getExtraField(String jsonPropertyName, Class<T> valueType) {
        return getExtraField(jsonPropertyName, (Type) valueType);
    }

    public <T> T getExtraField(String jsonPropertyName, TypeToken<T> valueType) {
        if (valueType == null) {
            throw new IllegalArgumentException("valueType must not be null");
        }
        return getExtraField(jsonPropertyName, valueType.getType());
    }

    /**
     * Gets an extra field or generated field using a reflective type, including
     * generic collection types.
     */
    @SuppressWarnings("unchecked")
    public <T> T getExtraField(String jsonPropertyName, Type valueType) {
        requireName(jsonPropertyName);
        requireType(valueType);
        Field field = getFieldMap(getClass()).get(key(jsonPropertyName));
        String storeKey = field == null ? jsonPropertyName : getJsonName(field);
        JsonElement element = extensionData == null ? null : extensionData.get(storeKey);
        if (element != null) {
            return (T) deserializerGson.fromJson(element, valueType);
        }
        if (field == null) {
            return null;
        }
        Object value = getFieldValue(field);
        if (value == null) {
            return null;
        }
        if (isAssignable(TypeToken.get(valueType).getRawType(), value.getClass())) {
            return (T) value;
        }
        return (T) deserializerGson.fromJson(serializerGson.toJsonTree(value), valueType);
    }

    /**
     * Optional-returning variant of {@link #getExtraField(String, Class)}.
     * Returns an empty optional for an absent or null value.
     */
    public <T> Optional<T> tryGetExtraField(String jsonPropertyName, Class<T> valueType) {
        requireName(jsonPropertyName);
        requireType(valueType);
        Field field = getFieldMap(getClass()).get(key(jsonPropertyName));
        String storeKey = field == null ? jsonPropertyName : getJsonName(field);
        if ((extensionData == null || !extensionData.containsKey(storeKey))
            && field == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(getExtraField(jsonPropertyName, valueType));
        } catch (com.google.gson.JsonParseException | IllegalStateException
                 | NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * Non-throwing variant that reports presence separately from the value, so a
     * present JSON null can be distinguished from an absent field.
     */
    public <T> boolean tryGetExtraField(String jsonPropertyName, Class<T> valueType,
                                        Consumer<? super T> valueConsumer) {
        requireName(jsonPropertyName);
        requireType(valueType);
        if (valueConsumer == null) {
            throw new IllegalArgumentException("valueConsumer must not be null");
        }
        Field field = getFieldMap(getClass()).get(key(jsonPropertyName));
        String storeKey = field == null ? jsonPropertyName : getJsonName(field);
        if ((extensionData == null || !extensionData.containsKey(storeKey))
            && field == null) {
            valueConsumer.accept(null);
            return false;
        }
        T value;
        try {
            value = getExtraField(jsonPropertyName, valueType);
        } catch (com.google.gson.JsonParseException | IllegalStateException
                 | NumberFormatException e) {
            valueConsumer.accept(null);
            return false;
        }
        valueConsumer.accept(value);
        return true;
    }

    /**
     * Registers the Gson instance used to convert values written to the overflow
     * store. Passing {@code null} restores the default Gson instance.
     */
    public static void setSerializerGson(Gson gson) {
        serializerGson = gson == null ? createDefaultGson() : gson;
    }

    /**
     * Registers the Gson instance used to materialize values read from the
     * overflow store. Passing {@code null} restores the default Gson instance.
     */
    public static void setDeserializerGson(Gson gson) {
        deserializerGson = gson == null ? createDefaultGson() : gson;
    }

    public static void setSerializerOptions(Gson gson) {
        setSerializerGson(gson);
    }

    public static void setDeserializerOptions(Gson gson) {
        setDeserializerGson(gson);
    }

    private static Gson createDefaultGson() {
        return new GsonBuilder()
            .registerTypeAdapterFactory(new ModelExtensionsTypeAdapterFactory())
            .create();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ModelExtensions)) {
            return false;
        }
        ModelExtensions that = (ModelExtensions) other;
        Map<String, JsonElement> thisData = extensionData == null
            ? Collections.<String, JsonElement>emptyMap() : extensionData;
        Map<String, JsonElement> thatData = that.extensionData == null
            ? Collections.<String, JsonElement>emptyMap() : that.extensionData;
        return thisData.equals(thatData);
    }

    @Override
    public int hashCode() {
        return extensionData == null ? 0 : extensionData.hashCode();
    }

    protected String toStringExtraFields() {
        return renderExtraFields(true);
    }

    protected String toDebugStringExtraFields() {
        return renderExtraFields(false);
    }

    private String renderExtraFields(boolean maskSensitiveValues) {
        if (extensionData == null || extensionData.isEmpty()) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (Map.Entry<String, JsonElement> entry : extensionData.entrySet()) {
            result.append("    ").append(entry.getKey()).append(": ");
            if (maskSensitiveValues && isSensitive(entry.getKey())) {
                result.append("[REDACTED]");
            } else {
                result.append(renderJson(entry.getValue(), maskSensitiveValues));
            }
            result.append('\n');
        }
        return result.toString();
    }

    private static String renderJson(JsonElement element, boolean maskSensitiveValues) {
        if (element == null || element.isJsonNull()) {
            return "null";
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            return element.getAsString();
        }
        if (!maskSensitiveValues || !element.isJsonObject()) {
            return element.isJsonArray() && maskSensitiveValues
                ? maskedCopy(element).toString() : element.toString();
        }
        JsonObject masked = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
            masked.add(entry.getKey(), isSensitive(entry.getKey())
                ? new JsonPrimitive("[REDACTED]")
                : maskedCopy(entry.getValue()));
        }
        return masked.toString();
    }

    private static JsonElement maskedCopy(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return element == null ? JsonNull.INSTANCE : element.deepCopy();
        }
        if (element.isJsonArray()) {
            JsonArray masked = new JsonArray();
            for (JsonElement item : element.getAsJsonArray()) {
                masked.add(maskedCopy(item));
            }
            return masked;
        }
        if (!element.isJsonObject()) {
            return element.deepCopy();
        }
        JsonObject masked = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
            masked.add(entry.getKey(), isSensitive(entry.getKey())
                ? new JsonPrimitive("[REDACTED]")
                : maskedCopy(entry.getValue()));
        }
        return masked;
    }

    private static boolean isSensitive(String name) {
        return SENSITIVE_FIELD_PATTERN.matcher(name.replaceAll("[^A-Za-z0-9]", "")).matches();
    }

    void captureExtraFields(JsonObject jsonObject) {
        Map<String, Field> fields = getFieldMap(getClass());
        for (Map.Entry<String, JsonElement> entry : jsonObject.entrySet()) {
            if (!fields.containsKey(key(entry.getKey()))) {
                putExtraField(entry.getKey(), entry.getValue().deepCopy());
            }
        }
    }

    static JsonObject normalizeMappedFieldNames(Class<?> type, JsonObject jsonObject) {
        JsonObject normalized = jsonObject.deepCopy();
        Map<String, Field> fields = getFieldMap(type);
        for (Map.Entry<String, Field> entry : fields.entrySet()) {
            String wireName = getJsonName(entry.getValue());
            if (!normalized.has(wireName)) {
                for (String name : jsonObject.keySet()) {
                    if (key(name).equals(key(wireName))) {
                        normalized.add(wireName, jsonObject.get(name));
                        normalized.remove(name);
                        break;
                    }
                }
            }
        }
        return normalized;
    }

    private void putExtraField(String name, JsonElement value) {
        if (extensionData == null) {
            extensionData = new LinkedHashMap<String, JsonElement>();
        }
        extensionData.put(name, value == null ? JsonNull.INSTANCE : value.deepCopy());
    }

    private void removeExtraField(String name) {
        if (extensionData != null) {
            extensionData.remove(name);
        }
    }

    static Map<String, Field> getFieldMap(Class<?> type) {
        Map<String, Field> existing = FIELD_MAPS.get(type);
        if (existing != null) {
            return existing;
        }
        Map<String, Field> fields = new LinkedHashMap<String, Field>();
        for (Class<?> current = type; current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                int modifiers = field.getModifiers();
                if (Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers)
                    || field.isSynthetic()) {
                    continue;
                }
                SerializedName serializedName = field.getAnnotation(SerializedName.class);
                String name = serializedName == null ? field.getName() : serializedName.value();
                if (!fields.containsKey(key(name))) {
                    fields.put(key(name), field);
                }
                if (serializedName != null) {
                    for (String alternate : serializedName.alternate()) {
                        if (!fields.containsKey(key(alternate))) {
                            fields.put(key(alternate), field);
                        }
                    }
                }
            }
        }
        Map<String, Field> immutable = Collections.unmodifiableMap(fields);
        Map<String, Field> raced = FIELD_MAPS.putIfAbsent(type, immutable);
        return raced == null ? immutable : raced;
    }

    static String getJsonName(Field field) {
        SerializedName serializedName = field.getAnnotation(SerializedName.class);
        return serializedName == null ? field.getName() : serializedName.value();
    }

    Object getFieldValue(Field field) {
        try {
            field.setAccessible(true);
            return field.get(this);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read model field " + field.getName(), e);
        }
    }

    private void setFieldValue(Field field, Object value) {
        try {
            field.setAccessible(true);
            field.set(this, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot write model field " + field.getName(), e);
        }
    }

    private static boolean isAssignable(Class<?> target, Class<?> actual) {
        return boxed(target).isAssignableFrom(boxed(actual));
    }

    private static Class<?> boxed(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == boolean.class) return Boolean.class;
        if (type == byte.class) return Byte.class;
        if (type == short.class) return Short.class;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == float.class) return Float.class;
        if (type == double.class) return Double.class;
        if (type == char.class) return Character.class;
        return type;
    }

    static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private static void requireName(String name) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("jsonPropertyName must not be null or empty");
        }
    }

    private static void requireType(Type type) {
        if (type == null) {
            throw new IllegalArgumentException("valueType must not be null");
        }
    }
}
