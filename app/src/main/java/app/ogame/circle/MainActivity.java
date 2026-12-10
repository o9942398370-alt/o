package app.ogame.circle;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int REQUEST_EXPORT_WORLD = 4101;
    private static final int REQUEST_IMPORT_WORLD = 4102;

    private WebView web;
    private String pendingWorldText;
    private String pendingWorldName = "world.world";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setHapticFeedbackEnabled(false);
        web.setLongClickable(false);
        web.setOnLongClickListener(v -> true);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        web.addJavascriptInterface(new GameBridge(), "NativeBridge");
        web.setWebViewClient(new WebViewClient());

        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private class GameBridge {
        @JavascriptInterface
        public void exportWorld(String name, String content) {
            runOnUiThread(() -> {
                pendingWorldText = content == null ? "" : content;
                String safe = name == null ? "world" : name.replaceAll("[^A-Za-z0-9_-]", "_");
                if (safe.isEmpty()) safe = "world";
                pendingWorldName = safe.endsWith(".world") ? safe : safe + ".world";

                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/octet-stream");
                intent.putExtra(Intent.EXTRA_TITLE, pendingWorldName);
                startActivityForResult(intent, REQUEST_EXPORT_WORLD);
            });
        }

        @JavascriptInterface
        public void importWorld() {
            runOnUiThread(() -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES,
                        new String[]{"application/octet-stream", "application/json", "text/plain"});
                startActivityForResult(intent, REQUEST_IMPORT_WORLD);
            });
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (requestCode == REQUEST_EXPORT_WORLD && web != null) {
                web.evaluateJavascript("window.onWorldExportResult(false)", null);
            }
            return;
        }

        Uri uri = data.getData();
        if (requestCode == REQUEST_EXPORT_WORLD) {
            boolean success = false;
            try (OutputStream output = getContentResolver().openOutputStream(uri, "w")) {
                if (output != null) {
                    output.write((pendingWorldText == null ? "" : pendingWorldText)
                            .getBytes(StandardCharsets.UTF_8));
                    output.flush();
                    success = true;
                }
            } catch (Exception ignored) {
                success = false;
            }
            pendingWorldText = null;
            if (web != null) {
                web.evaluateJavascript("window.onWorldExportResult(" + success + ")", null);
            }
        } else if (requestCode == REQUEST_IMPORT_WORLD) {
            try (InputStream input = getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                if (input == null) throw new IllegalStateException("Unable to open world file");
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    bytes.write(buffer, 0, count);
                }
                String content = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
                String quoted = JSONObject.quote(content);
                if (web != null) {
                    web.evaluateJavascript("window.receiveWorldFile(" + quoted + ")", null);
                }
            } catch (Exception ignored) {
                if (web != null) {
                    web.evaluateJavascript("window.receiveWorldFile('invalid')", null);
                }
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (web != null) web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.removeJavascriptInterface("NativeBridge");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
