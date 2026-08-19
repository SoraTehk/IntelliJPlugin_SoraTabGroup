// Copyright (C) 2026 SoraTehk
// SPDX-License-Identifier: GPL-3.0-or-later

package dev.soratehk.soratabgroup.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

// One insertion-ordered object of JSON data, free of IntelliJ Platform types.
public record JsonData(@NotNull Map<String, Object> Values) {

    // The adapter unwraps nested JsonData, which would otherwise serialize as its single
    // component. serializeNulls keeps absent values as explicit nulls instead of dropping
    // the keys.
    private static final Gson kGson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().serializeNulls().registerTypeAdapter(JsonData.class, (JsonSerializer<JsonData>) (data, type, context) -> context.serialize(data.Values())).create();

    public static @NotNull JsonData Create() {
        return new JsonData(new LinkedHashMap<>());
    }

    public @NotNull JsonData Put(@NotNull String key, @Nullable Object value) {
        Values.put(key, value);
        return this;
    }

    public @NotNull String Serialize() {
        return kGson.toJson(this);
    }
}
