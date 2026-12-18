package com.geargames.artofwar;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import javax.microedition.lcdui.ResourceLoader;
import javax.microedition.midlet.MIDlet;

public final class MainActivity extends Activity {
    private static final String TAG = "ArtOfWar";
    private static final short MAX_RESOURCE = 30000;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams params = getWindow().getAttributes();
            params.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(params);
        }
        hideSystemBars();
        ResourceLoader.appContext = getApplicationContext();
        System.setProperty("microedition.locale", "en-US");
        System.setProperty("microedition.platform", "Nokia6280");
        MIDlet.onDestroyCallback = () -> runOnUiThread(this::finish);
        setContentView(new GameSurface());
        new Thread(this::startGame, "ArtOfWar startup").start();
    }

    private void startGame() {
        try {
            Class<?> type = Class.forName("ArtOfWar");
            Method start = type.getDeclaredMethod("startApp");
            start.setAccessible(true);
            start.invoke(type.getDeclaredConstructor().newInstance());
            Log.i(TAG, "ArtOfWar MIDlet started");
        } catch (ReflectiveOperationException | LinkageError e) {
            Log.e(TAG, "Could not start ArtOfWar", e);
            runOnUiThread(() -> {
                if (!isFinishing()) {
                    new AlertDialog.Builder(this)
                            .setMessage("Art of War gagal dimulai.")
                            .setPositiveButton(android.R.string.ok, (dialog, which) -> finish())
                            .show();
                }
            });
        }
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) hideSystemBars();
    }

    @Override
    protected void onPause() {
        super.onPause();
        javax.microedition.lcdui.Canvas game = javax.microedition.lcdui.Canvas.currentInstance;
        if (game != null) game.dispatchHideNotify();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
        javax.microedition.lcdui.Canvas game = javax.microedition.lcdui.Canvas.currentInstance;
        if (game != null) game.dispatchShowNotify();
    }

    private void showCheatStatus(String message) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private static Field findShortArrayField(Class<?> type, String name) {
        for (Field field : type.getDeclaredFields()) {
            if (name.equals(field.getName()) && field.getType() == short[].class) {
                field.setAccessible(true);
                return field;
            }
        }
        return null;
    }

    private void applyResourceCheat(boolean addCredits, boolean addEnergy, boolean maximize) {
        javax.microedition.lcdui.Canvas game = javax.microedition.lcdui.Canvas.currentInstance;
        if (game == null || !"e".equals(game.getClass().getName())) {
            showCheatStatus("Mulai misi dulu untuk mengaktifkan cheat.");
            return;
        }
        try {
            Class<?> engine = game.getClass();
            Field resourcesField = findShortArrayField(engine, "a");
            if (resourcesField == null) {
                showCheatStatus("Cheat gagal diterapkan.");
                return;
            }
            short[] resources = (short[]) resourcesField.get(game);
            if (resources == null || resources.length < 2) {
                showCheatStatus("Mulai misi dulu untuk mengaktifkan cheat.");
                return;
            }
            if (addCredits) {
                resources[0] = maximize ? MAX_RESOURCE : (short) Math.min(MAX_RESOURCE, resources[0] + 10000);
            }
            if (addEnergy) {
                resources[1] = maximize ? MAX_RESOURCE : (short) Math.min(MAX_RESOURCE, resources[1] + 10000);
            }
            if (maximize) {
                showCheatStatus("Kredit & Energi diatur ke 30.000.");
            } else if (addCredits) {
                showCheatStatus("Kredit sekarang: " + resources[0]);
            } else {
                showCheatStatus("Energi sekarang: " + resources[1]);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.e(TAG, "Resource cheat failed", e);
            showCheatStatus("Cheat gagal diterapkan.");
        }
    }

    public void showCheatDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK);
        builder.setTitle("Cheat Art of War");
        builder.setItems(new String[]{
                "Tambah Kredit (+10.000)",
                "Tambah Energi (+10.000)",
                "Kredit & Energi Maksimal (30.000)",
                "Restart Game"
        }, (dialog, action) -> {
            if (action == 3) {
                recreate();
            } else if (action == 0) {
                applyResourceCheat(true, false, false);
            } else if (action == 1) {
                applyResourceCheat(false, true, false);
            } else if (action == 2) {
                applyResourceCheat(true, true, true);
            }
        });
        builder.setNegativeButton("Tutup", null);
        AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(closed -> hideSystemBars());
        dialog.show();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK: key = -7; break;
            case KeyEvent.KEYCODE_MENU: key = -6; break;
            case KeyEvent.KEYCODE_DPAD_UP: key = -1; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: key = -2; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: key = -3; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: key = -4; break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER: key = -5; break;
            case KeyEvent.KEYCODE_0: key = 48; break;
            default: return super.dispatchKeyEvent(event);
        }
        javax.microedition.lcdui.Canvas game = javax.microedition.lcdui.Canvas.currentInstance;
        if (game == null) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN) game.dispatchKeyPressed(key);
        if (event.getAction() == KeyEvent.ACTION_UP) game.dispatchKeyReleased(key);
        return true;
    }

    private static final class PadButton {
        final String label;
        final int keyCode;
        final RectF bounds = new RectF();
        boolean pressed;

        PadButton(String label, int keyCode) {
            this.label = label;
            this.keyCode = keyCode;
        }
    }

    private final class GameSurface extends SurfaceView implements SurfaceHolder.Callback,
            javax.microedition.lcdui.Canvas.SurfacePresenter {
        private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint bgPaint = new Paint();
        private final Paint padBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint padPressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint padRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint padTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cheatBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cheatRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF gameDest = new RectF();
        private final Rect srcRect = new Rect();
        private final RectF rectCheat = new RectF();
        private final PadButton[] buttons = {
                new PadButton("▲", -1),
                new PadButton("▼", -2),
                new PadButton("◀", -3),
                new PadButton("▶", -4),
                new PadButton("OK", -5),
                new PadButton("LSK", -6),
                new PadButton("RSK", -7),
                new PadButton("0", 48),
        };
        private final Map<Integer, PadButton> activePointers = new HashMap<>();
        private volatile boolean ready;

        GameSurface() {
            super(MainActivity.this);
            getHolder().addCallback(this);
            bgPaint.setColor(0xFF000000);
            padBgPaint.setColor(0x551F2937);
            padPressedPaint.setColor(0xAAD97706);
            padRimPaint.setStyle(Paint.Style.STROKE);
            padRimPaint.setColor(0x889CA3AF);
            padTextPaint.setColor(0xEEFFFFFF);
            padTextPaint.setTextAlign(Paint.Align.CENTER);
            padTextPaint.setFakeBoldText(true);
            cheatBgPaint.setColor(0xAAD97706);
            cheatRimPaint.setStyle(Paint.Style.STROKE);
            cheatRimPaint.setColor(0x99FDE68A);
        }

        @Override
        public void surfaceCreated(SurfaceHolder holder) {
            ready = true;
            javax.microedition.lcdui.Canvas.presenter = this;
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            float d = getResources().getDisplayMetrics().density;
            gameDest.set(0f, 0f, width, height);

            float bw = 82f * d, bh = 28f * d, pad = 10f * d;
            rectCheat.set(width - bw - pad, pad, width - pad, pad + bh);
            cheatRimPaint.setStrokeWidth(1.2f * d);
            padRimPaint.setStrokeWidth(1.4f * d);
            padTextPaint.setTextSize(14f * d);

            // Overlay translucent D-pad and softkeys at the bottom of the fullscreen view
            float ctrlTop = height * 0.73f + 8f * d;
            float ctrlH = height - ctrlTop - 10f * d;
            float cell = Math.min(ctrlH / 3.05f, (width * 0.48f) / 3.05f);
            float cx = 16f * d + cell * 1.5f;
            float cy = ctrlTop + ctrlH / 2f;
            buttons[0].bounds.set(cx - cell * 0.46f, cy - cell * 1.46f, cx + cell * 0.46f, cy - cell * 0.54f); // UP
            buttons[1].bounds.set(cx - cell * 0.46f, cy + cell * 0.54f, cx + cell * 0.46f, cy + cell * 1.46f); // DOWN
            buttons[2].bounds.set(cx - cell * 1.46f, cy - cell * 0.46f, cx - cell * 0.54f, cy + cell * 0.46f); // LEFT
            buttons[3].bounds.set(cx + cell * 0.54f, cy - cell * 0.46f, cx + cell * 1.46f, cy + cell * 0.46f); // RIGHT
            buttons[4].bounds.set(cx - cell * 0.46f, cy - cell * 0.46f, cx + cell * 0.46f, cy + cell * 0.46f); // OK

            float rx = width - 16f * d;
            float sw = Math.min(84f * d, width * 0.22f);
            float sh = Math.min(54f * d, ctrlH * 0.40f);
            buttons[5].bounds.set(rx - sw * 2.12f, cy - sh - 6f * d, rx - sw * 1.12f, cy - 6f * d); // LSK
            buttons[6].bounds.set(rx - sw, cy - sh - 6f * d, rx, cy - 6f * d); // RSK
            buttons[7].bounds.set(rx - sw * 1.56f, cy + 6f * d, rx - sw * 0.56f, cy + 6f * d + sh); // 0

            onFrameReady(javax.microedition.lcdui.Canvas.screenBitmap);
        }

        @Override
        public void surfaceDestroyed(SurfaceHolder holder) {
            ready = false;
            if (javax.microedition.lcdui.Canvas.presenter == this) {
                javax.microedition.lcdui.Canvas.presenter = null;
            }
        }

        @Override
        public void onFrameReady(Bitmap bitmap) {
            if (bitmap == null || !ready) return;
            SurfaceHolder holder = getHolder();
            Canvas output = holder.lockCanvas();
            if (output == null) return;
            try {
                output.drawRect(0, 0, output.getWidth(), output.getHeight(), bgPaint);
                synchronized (javax.microedition.lcdui.Canvas.renderLock) {
                    srcRect.set(0, 0, bitmap.getWidth(), bitmap.getHeight());
                    output.drawBitmap(bitmap, srcRect, gameDest, bitmapPaint);
                }
                Paint.FontMetrics fm = padTextPaint.getFontMetrics();
                float textOffset = -(fm.ascent + fm.descent) / 2f;
                for (PadButton btn : buttons) {
                    float r = btn.bounds.height() * 0.25f;
                    output.drawRoundRect(btn.bounds, r, r, btn.pressed ? padPressedPaint : padBgPaint);
                    output.drawRoundRect(btn.bounds, r, r, padRimPaint);
                    output.drawText(btn.label, btn.bounds.centerX(), btn.bounds.centerY() + textOffset, padTextPaint);
                }
                if (!rectCheat.isEmpty()) {
                    float r = rectCheat.height() * 0.45f;
                    output.drawRoundRect(rectCheat, r, r, cheatBgPaint);
                    output.drawRoundRect(rectCheat, r, r, cheatRimPaint);
                    output.drawText("CHEAT", rectCheat.centerX(), rectCheat.centerY() + textOffset, padTextPaint);
                }
            } finally {
                holder.unlockCanvasAndPost(output);
            }
        }

        private PadButton findButton(float x, float y) {
            for (PadButton btn : buttons) {
                if (x >= btn.bounds.left - 6f && x <= btn.bounds.right + 6f
                        && y >= btn.bounds.top - 6f && y <= btn.bounds.bottom + 6f) {
                    return btn;
                }
            }
            return null;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            int idx = event.getActionIndex();
            int pid = event.getPointerId(idx);
            float tx = event.getX(idx);
            float ty = event.getY(idx);

            if ((action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN)
                    && !rectCheat.isEmpty()
                    && tx >= rectCheat.left - 8f && tx <= rectCheat.right + 8f
                    && ty >= rectCheat.top - 8f && ty <= rectCheat.bottom + 8f) {
                showCheatDialog();
                return true;
            }

            javax.microedition.lcdui.Canvas game = javax.microedition.lcdui.Canvas.currentInstance;
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                PadButton btn = findButton(tx, ty);
                if (btn != null) {
                    btn.pressed = true;
                    activePointers.put(pid, btn);
                    if (game != null) game.dispatchKeyPressed(btn.keyCode);
                    onFrameReady(javax.microedition.lcdui.Canvas.screenBitmap);
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
                if (action == MotionEvent.ACTION_CANCEL) {
                    for (PadButton btn : activePointers.values()) {
                        btn.pressed = false;
                        if (game != null) game.dispatchKeyReleased(btn.keyCode);
                    }
                    activePointers.clear();
                } else {
                    PadButton btn = activePointers.remove(pid);
                    if (btn != null) {
                        btn.pressed = false;
                        if (game != null) game.dispatchKeyReleased(btn.keyCode);
                    }
                }
                onFrameReady(javax.microedition.lcdui.Canvas.screenBitmap);
            }
            return true;
        }
    }
}
