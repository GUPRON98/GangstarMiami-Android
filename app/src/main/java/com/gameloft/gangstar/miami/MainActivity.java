package com.gameloft.gangstar.miami;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Matrix;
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
import javax.microedition.lcdui.ResourceLoader;
import javax.microedition.midlet.MIDlet;

public final class MainActivity extends Activity {
    private static final String TAG = "GangstarMiami";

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
        System.setProperty("microedition.platform", "SamsungS8000");
        MIDlet.onDestroyCallback = () -> runOnUiThread(this::finish);
        setContentView(new GameSurface());
        new Thread(this::startGame, "Gangstar startup").start();
    }

    private void startGame() {
        try {
            Class<?> type = Class.forName("GloftGAN3");
            Method start = type.getMethod("startApp");
            start.invoke(type.getDeclaredConstructor().newInstance());
            Log.i(TAG, "Gangstar MIDlet started");
        } catch (ReflectiveOperationException | LinkageError e) {
            Log.e(TAG, "Could not start Gangstar", e);
            runOnUiThread(() -> {
                if (!isFinishing()) {
                    new AlertDialog.Builder(this)
                            .setMessage("Gangstar gagal dimulai.")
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

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK: key = -7; break;
            case KeyEvent.KEYCODE_DPAD_UP: key = -1; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: key = -2; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: key = -3; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: key = -4; break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER: key = -5; break;
            default: return super.dispatchKeyEvent(event);
        }
        javax.microedition.lcdui.Canvas game = javax.microedition.lcdui.Canvas.currentInstance;
        if (game == null) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN) game.dispatchKeyPressed(key);
        if (event.getAction() == KeyEvent.ACTION_UP) game.dispatchKeyReleased(key);
        return true;
    }

    private void showCheatStatus(String message) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void invokeEngineCheat(String methodName, String successMessage) {
        try {
            Class<?> engine = Class.forName("j");
            Method method = engine.getDeclaredMethod(methodName);
            method.setAccessible(true);
            method.invoke(null);
            showCheatStatus(successMessage);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.e(TAG, "Cheat failed: " + methodName, e);
            showCheatStatus("Cheat gagal diterapkan.");
        }
    }

    private void toggleGodMode() {
        try {
            Class<?> engine = Class.forName("j");
            Field godField = engine.getDeclaredField("e");
            godField.setAccessible(true);
            boolean enabled = godField.getBoolean(null);
            Method toggle = engine.getDeclaredMethod(enabled ? "o" : "n");
            toggle.setAccessible(true);
            toggle.invoke(null);
            showCheatStatus(enabled ? "God Mode: NONAKTIF" : "God Mode: AKTIF");
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.e(TAG, "Could not toggle God Mode", e);
            showCheatStatus("Cheat God Mode gagal.");
        }
    }

    public void showCheatDialog() {
        boolean godEnabled = false;
        try {
            Field godField = Class.forName("j").getDeclaredField("e");
            godField.setAccessible(true);
            godEnabled = godField.getBoolean(null);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        String godLabel = godEnabled ? "God Mode: AKTIF (Matikan)" : "God Mode: NONAKTIF (Aktifkan)";
        AlertDialog.Builder builder = new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK);
        builder.setTitle("Cheat Gangstar Miami");
        builder.setItems(new String[]{
                "Tambah Uang (+$9,999,999)",
                godLabel,
                "Buka Semua Misi",
                "Restart Game"
        }, (dialog, action) -> {
            if (action == 3) {
                recreate();
                return;
            }
            if (javax.microedition.lcdui.Canvas.currentInstance == null) {
                showCheatStatus("Game masih dimuat.");
                return;
            }
            if (action == 0) {
                invokeEngineCheat("q", "Uang bertambah $9,999,999.");
            } else if (action == 1) {
                toggleGodMode();
            } else if (action == 2) {
                invokeEngineCheat("p", "Semua misi terbuka.");
            }
        });
        builder.setNegativeButton("Tutup", null);
        AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(closed -> hideSystemBars());
        dialog.show();
    }

    private final class GameSurface extends SurfaceView implements SurfaceHolder.Callback,
            javax.microedition.lcdui.Canvas.SurfacePresenter {
        private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint cheatBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cheatRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cheatTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rectCheat = new RectF();
        private final Matrix gameToScreen = new Matrix();
        private volatile boolean ready;
        private int pointerId = -1;
        private int gameX;
        private int gameY;

        GameSurface() {
            super(MainActivity.this);
            getHolder().addCallback(this);
            cheatBgPaint.setColor(0xCCD97706);
            cheatRimPaint.setStyle(Paint.Style.STROKE);
            cheatRimPaint.setColor(0x99FDE68A);
            cheatTextPaint.setColor(Color.WHITE);
            cheatTextPaint.setTextAlign(Paint.Align.CENTER);
            cheatTextPaint.setFakeBoldText(true);
        }

        @Override
        public void surfaceCreated(SurfaceHolder holder) {
            ready = true;
            javax.microedition.lcdui.Canvas.presenter = this;
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            float d = getResources().getDisplayMetrics().density;
            float bw = 82f * d, bh = 28f * d, pad = 10f * d;
            rectCheat.set(width - bw - pad, pad, width - pad, pad + bh);
            cheatRimPaint.setStrokeWidth(1.2f * d);
            cheatTextPaint.setTextSize(11f * d);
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
                // The Samsung edition draws sideways into its portrait Java ME canvas.
                gameToScreen.setRotate(-90);
                gameToScreen.postTranslate(0, bitmap.getWidth());
                gameToScreen.postScale((float) output.getWidth() / bitmap.getHeight(),
                        (float) output.getHeight() / bitmap.getWidth());
                synchronized (javax.microedition.lcdui.Canvas.renderLock) {
                    output.drawBitmap(bitmap, gameToScreen, bitmapPaint);
                }
                if (!rectCheat.isEmpty()) {
                    float r = rectCheat.height() * 0.45f;
                    Paint.FontMetrics fm = cheatTextPaint.getFontMetrics();
                    float ty = rectCheat.centerY() - (fm.ascent + fm.descent) / 2f;
                    output.drawRoundRect(rectCheat, r, r, cheatBgPaint);
                    output.drawRoundRect(rectCheat, r, r, cheatRimPaint);
                    output.drawText("CHEAT", rectCheat.centerX(), ty, cheatTextPaint);
                }
            } finally {
                holder.unlockCanvasAndPost(output);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            float tx = event.getX();
            float ty = event.getY();
            if (!rectCheat.isEmpty()
                    && tx >= rectCheat.left - 8f && tx <= rectCheat.right + 8f
                    && ty >= rectCheat.top - 8f && ty <= rectCheat.bottom + 8f) {
                if (action == MotionEvent.ACTION_DOWN) {
                    showCheatDialog();
                }
                return true;
            }
            javax.microedition.lcdui.Canvas game = javax.microedition.lcdui.Canvas.currentInstance;
            if (game == null || getWidth() == 0 || getHeight() == 0) return true;
            if (action == MotionEvent.ACTION_DOWN) pointerId = event.getPointerId(0);
            int index = event.findPointerIndex(pointerId);
            if (index >= 0) {
                gameX = game.getWidth() - 1 - scale(event.getY(index), getHeight(), game.getWidth());
                gameY = scale(event.getX(index), getWidth(), game.getHeight());
            }
            if (action == MotionEvent.ACTION_DOWN) {
                game.dispatchPointerPressed(gameX, gameY);
            } else if (action == MotionEvent.ACTION_MOVE && index >= 0) {
                game.dispatchPointerDragged(gameX, gameY);
            } else if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP
                    || (action == MotionEvent.ACTION_POINTER_UP && index == event.getActionIndex())) {
                if (pointerId != -1) game.dispatchPointerReleased(gameX, gameY);
                pointerId = -1;
            }
            return true;
        }

        private int scale(float coordinate, int physicalSize, int gameSize) {
            return Math.max(0, Math.min(gameSize - 1, (int) (coordinate * gameSize / physicalSize)));
        }
    }
}
