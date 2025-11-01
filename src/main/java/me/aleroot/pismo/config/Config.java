package me.aleroot.pismo.config;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.json.JsonObject;

public class Config {

    private static final String CONFIG_FILE = "application.json";

    public static Future<JsonObject> load(Vertx vertx) {
        return vertx.fileSystem().readFile(CONFIG_FILE)
                .map(Buffer::toJsonObject);
    }
}