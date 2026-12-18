package javax.microedition.lcdui;

import android.content.Context;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;

public final class ResourceLoader {
    public static Context appContext;

    private ResourceLoader() {}

    public static InputStream open(Class<?> owner, String path) {
        return open(path);
    }

    public static InputStream open(String path) {
        if (appContext == null || path == null) return null;
        String asset = path.startsWith("/") ? path.substring(1) : path;
        try {
            return appContext.getAssets().open(asset);
        } catch (IOException e) {
            Log.w("GangstarMiami", "Missing asset: " + asset, e);
            return null;
        }
    }
}
