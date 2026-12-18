package javax.microedition.midlet;

import java.util.HashMap;

public abstract class MIDlet {
    public static MIDlet instance;
    public static volatile Runnable onDestroyCallback;
    public static HashMap<String, String> appProperties = new HashMap<>();

    static {
        appProperties.put("MIDlet-1", "ArtOfWar, /icon.png, ArtOfWar");
        appProperties.put("MIDlet-Icon", "/icon.png");
        appProperties.put("MIDlet-Name", "ArtOfWar");
        appProperties.put("MIDlet-Vendor", "Gameloft SA");
        appProperties.put("MIDlet-Version", "1.0.8");
        appProperties.put("SEMC-Screen-Size", "480,800");
        appProperties.put("MIDlet-Touch-Support", "TRUE");
        appProperties.put("MIDlet-Data-Size", "8192");
        appProperties.put("Manifest-Version", "1.0");
        appProperties.put("MicroEdition-Configuration", "CLDC-1.1");
        appProperties.put("MicroEdition-Profile", "MIDP-2.0");
        appProperties.put("microedition.locale", "en");
    }

    public MIDlet() {
        instance = this;
    }

    protected abstract void startApp() throws MIDletStateChangeException;
    protected abstract void pauseApp();
    protected abstract void destroyApp(boolean unconditional) throws MIDletStateChangeException;

    public void notifyDestroyed() {
        Runnable cb = onDestroyCallback;
        if (cb != null) {
            cb.run();
        }
    }

    public void notifyPaused() {}

    public boolean platformRequest(String url) {
        return false;
    }

    public String getAppProperty(String key) {
        return appProperties.get(key);
    }
}
