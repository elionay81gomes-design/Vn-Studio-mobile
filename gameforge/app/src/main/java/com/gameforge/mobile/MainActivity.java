package com.gameforge.mobile;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {
    private static final int REQUEST_IMPORT_PROJECT = 4701;
    private static final int MAX_PROJECT_BYTES = 5 * 1024 * 1024;

    private WebView webView;
    private NativeBridge nativeBridge;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF0B111B);
        getWindow().setNavigationBarColor(0xFF0B111B);

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setDefaultTextEncodingName("UTF-8");

        webView.setBackgroundColor(0xFF0B111B);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Keep the IDE self-contained: the editor and preview are local.
                return !"file".equalsIgnoreCase(request.getUrl().getScheme());
            }
        });

        nativeBridge = new NativeBridge(this);
        webView.addJavascriptInterface(nativeBridge, "GameForgeNative");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_IMPORT_PROJECT || resultCode != RESULT_OK || data == null) {
            return;
        }

        Uri uri = data.getData();
        if (uri == null) return;

        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) throw new IllegalStateException("Não foi possível abrir o arquivo.");
            byte[] bytes = readLimited(input, MAX_PROJECT_BYTES);
            String json;
            if (bytes.length >= 2 && bytes[0] == 'P' && bytes[1] == 'K') {
                json = extractProjectJson(bytes);
            } else {
                json = new String(bytes, StandardCharsets.UTF_8);
            }
            // JSONObject.quote prevents imported text from becoming executable JavaScript.
            String quoted = JSONObject.quote(json);
            webView.evaluateJavascript("window.importProjectJson && window.importProjectJson(" + quoted + ");", null);
            Toast.makeText(this, "Backup importado. Confira o projeto antes de salvar.", Toast.LENGTH_SHORT).show();
        } catch (Exception error) {
            Toast.makeText(this, "Falha ao importar: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static String extractProjectJson(byte[] archive) throws Exception {
        try (java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(
                new java.io.ByteArrayInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if ("gameforge-project.json".equals(entry.getName())) {
                    byte[] json = readLimited(zip, MAX_PROJECT_BYTES);
                    return new String(json, StandardCharsets.UTF_8);
                }
            }
        }
        throw new IllegalArgumentException("O ZIP não contém gameforge-project.json.");
    }

    private static byte[] readLimited(InputStream input, int limit) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > limit) throw new IllegalArgumentException("O backup excede 5 MB.");
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }

    private File projectDirectory() throws Exception {
        File dir = new File(getFilesDir(), "gameforge-projects");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Não foi possível criar a pasta de projetos.");
        }
        return dir;
    }

    private static String safeProjectName(String name) {
        if (name == null) return "Meu projeto";
        String safe = name.trim().replaceAll("[^A-Za-z0-9._ -]", "_");
        safe = safe.replace("..", "_");
        if (safe.isEmpty()) safe = "Meu projeto";
        if (safe.length() > 48) safe = safe.substring(0, 48);
        return safe;
    }

    private static String safeEntryName(String name) {
        if (name == null) return null;
        String normalized = name.replace('\\', '/');
        if (normalized.startsWith("/") || normalized.contains("../") || normalized.equals("..")) return null;
        String[] parts = normalized.split("/");
        for (String part : parts) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) return null;
            if (!part.matches("[A-Za-z0-9._ -]+")) return null;
        }
        return normalized;
    }

    private static String readText(File file) throws Exception {
        try (FileInputStream input = new FileInputStream(file);
             InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
             BufferedReader buffered = new BufferedReader(reader)) {
            StringBuilder result = new StringBuilder();
            char[] buffer = new char[8192];
            int count;
            while ((count = buffered.read(buffer)) != -1) result.append(buffer, 0, count);
            return result.toString();
        }
    }

    public final class NativeBridge {
        private final Activity activity;

        NativeBridge(Activity activity) {
            this.activity = activity;
        }

        @JavascriptInterface
        public String saveProject(String name, String json) {
            try {
                if (json == null || json.getBytes(StandardCharsets.UTF_8).length > MAX_PROJECT_BYTES) {
                    return new JSONObject().put("ok", false).put("error", "Projeto maior que 5 MB.").toString();
                }
                JSONObject parsed = new JSONObject(json);
                String safeName = safeProjectName(name);
                parsed.put("projectName", safeName);
                parsed.put("savedAt", System.currentTimeMillis());

                File destination = new File(projectDirectory(), safeName + ".json");
                File temporary = new File(projectDirectory(), safeName + ".json.tmp");
                try (FileOutputStream output = new FileOutputStream(temporary)) {
                    output.write(parsed.toString(2).getBytes(StandardCharsets.UTF_8));
                    output.flush();
                    output.getFD().sync();
                }
                if (destination.exists() && !destination.delete()) {
                    throw new IllegalStateException("Não foi possível atualizar o projeto.");
                }
                if (!temporary.renameTo(destination)) {
                    throw new IllegalStateException("Não foi possível concluir a gravação.");
                }
                return new JSONObject().put("ok", true).put("name", safeName).toString();
            } catch (Exception error) {
                try {
                    return new JSONObject().put("ok", false).put("error", error.getMessage()).toString();
                } catch (JSONException ignored) {
                    return "{\"ok\":false,\"error\":\"Falha ao salvar.\"}";
                }
            }
        }

        @JavascriptInterface
        public String listProjects() {
            JSONArray result = new JSONArray();
            try {
                File[] files = projectDirectory().listFiles((dir, name) -> name.endsWith(".json"));
                if (files != null) {
                    java.util.Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
                    for (File file : files) {
                        JSONObject item = new JSONObject();
                        item.put("name", file.getName().substring(0, file.getName().length() - 5));
                        item.put("updated", file.lastModified());
                        item.put("sizeBytes", file.length());
                        result.put(item);
                    }
                }
            } catch (Exception ignored) { }
            return result.toString();
        }

        @JavascriptInterface
        public String loadProject(String name) {
            try {
                File file = new File(projectDirectory(), safeProjectName(name) + ".json");
                if (!file.isFile()) return new JSONObject().put("ok", false).put("error", "Projeto não encontrado.").toString();
                JSONObject project = new JSONObject(readText(file));
                project.put("ok", true);
                return project.toString();
            } catch (Exception error) {
                try {
                    return new JSONObject().put("ok", false).put("error", error.getMessage()).toString();
                } catch (JSONException ignored) {
                    return "{\"ok\":false,\"error\":\"Falha ao abrir projeto.\"}";
                }
            }
        }

        @JavascriptInterface
        public String deleteProject(String name) {
            try {
                File file = new File(projectDirectory(), safeProjectName(name) + ".json");
                boolean deleted = file.isFile() && file.delete();
                return new JSONObject().put("ok", deleted).put("error", deleted ? "" : "Não foi possível excluir.").toString();
            } catch (Exception error) {
                return "{\"ok\":false,\"error\":\"Falha ao excluir projeto.\"}";
            }
        }

        @JavascriptInterface
        public String runPython(String source) {
            try {
                if (source == null) source = "";
                if (source.length() > 100000) return "ERRO: código acima do limite de 100 KB.";
                if (!Python.isStarted()) {
                    synchronized (Python.class) {
                        if (!Python.isStarted()) Python.start(new AndroidPlatform(activity));
                    }
                }
                PyObject runner = Python.getInstance().getModule("gameforge_runner");
                return runner.callAttr("run_code", source).toString();
            } catch (Throwable error) {
                return "ERRO AO INICIAR PYTHON\n" + android.util.Log.getStackTraceString(error);
            }
        }

        @JavascriptInterface
        public String runtimeInfo() {
            try {
                if (!Python.isStarted()) {
                    synchronized (Python.class) {
                        if (!Python.isStarted()) Python.start(new AndroidPlatform(activity));
                    }
                }
                PyObject sys = Python.getInstance().getModule("sys");
                PyObject runner = Python.getInstance().getModule("gameforge_runner");
                return new JSONObject()
                    .put("python", sys.get("version").toString())
                    .put("numpy", Python.getInstance().getModule("numpy").get("__version__").toString())
                    .put("pillow", Python.getInstance().getModule("PIL").get("__version__").toString())
                    .toString();
            } catch (Throwable error) {
                return new JSONObject().toString();
            }
        }

        @JavascriptInterface
        public void openImportPicker() {
            activity.runOnUiThread(() -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                activity.startActivityForResult(intent, REQUEST_IMPORT_PROJECT);
            });
        }

        @JavascriptInterface
        public String exportProject(String name, String json) {
            try {
                JSONObject project = new JSONObject(json);
                JSONArray files = project.optJSONArray("files");
                if (files == null || files.length() == 0) throw new IllegalArgumentException("O projeto não tem arquivos.");
                File documents = activity.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
                if (documents == null) throw new IllegalStateException("Pasta de documentos indisponível.");
                if (!documents.exists() && !documents.mkdirs()) throw new IllegalStateException("Não foi possível criar a pasta de exportação.");

                String safeName = safeProjectName(name);
                File zipFile = new File(documents, safeName.replaceAll("\\s+", "_") + ".zip");
                try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(zipFile))) {
                    for (int i = 0; i < files.length(); i++) {
                        JSONObject item = files.getJSONObject(i);
                        String entryName = safeEntryName(item.optString("name", "arquivo_" + i + ".txt"));
                        if (entryName == null) continue;
                        zip.putNextEntry(new ZipEntry(entryName));
                        zip.write(item.optString("code", "").getBytes(StandardCharsets.UTF_8));
                        zip.closeEntry();
                    }
                    zip.putNextEntry(new ZipEntry("gameforge-project.json"));
                    zip.write(project.toString(2).getBytes(StandardCharsets.UTF_8));
                    zip.closeEntry();
                }

                Uri uri = FileProvider.getUriForFile(activity, getPackageName() + ".fileprovider", zipFile);
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("application/zip");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.setClipData(ClipData.newUri(activity.getContentResolver(), safeName, uri));
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.runOnUiThread(() -> activity.startActivity(Intent.createChooser(share, "Exportar projeto GameForge")));
                return new JSONObject().put("ok", true).put("file", zipFile.getName()).toString();
            } catch (Exception error) {
                try {
                    return new JSONObject().put("ok", false).put("error", error.getMessage()).toString();
                } catch (JSONException ignored) {
                    return "{\"ok\":false,\"error\":\"Falha ao exportar.\"}";
                }
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
