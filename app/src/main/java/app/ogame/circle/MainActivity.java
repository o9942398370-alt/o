package app.ogame.circle;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public class MainActivity extends Activity {
    private static final int REQUEST_EXPORT_WORLD = 4101;
    private static final int REQUEST_IMPORT_WORLD = 4102;
    private static final int REQUEST_EXPORT_CONTROLLER = 4103;
    private static final int REQUEST_IMPORT_CONTROLLER = 4104;
    private static final int REQUEST_NEARBY_WIFI = 4201;
    private Runnable pendingLanAction;
    private static final String SERVICE_TYPE = "_ogame._tcp.";

    private WebView web;
    private String pendingText;
    private String pendingName = "world.world";
    private int pendingExportRequest = REQUEST_EXPORT_WORLD;

    private NsdManager nsd;
    private NsdManager.RegistrationListener registrationListener;
    private NsdManager.DiscoveryListener discoveryListener;
    private String registeredServiceName;
    private final Map<String, NsdServiceInfo> discovered = new java.util.concurrent.ConcurrentHashMap<>();

    private volatile ServerSocket serverSocket;
    private Thread acceptThread;
    private final CopyOnWriteArrayList<ClientSession> clients = new CopyOnWriteArrayList<>();
    private volatile String roomWorld;
    private volatile String hostState = "{\"id\":\"host\",\"name\":\"Host\",\"x\":0,\"z\":0}";
    private volatile Socket outgoingSocket;
    private volatile PrintWriter outgoingWriter;
    private Thread outgoingReader;
    private final String localId = UUID.randomUUID().toString();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        nsd = (NsdManager) getSystemService(NSD_SERVICE);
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
            runOnUiThread(() -> createTextDocument(name, content, ".world", REQUEST_EXPORT_WORLD));
        }

        @JavascriptInterface
        public void importWorld() {
            runOnUiThread(() -> openTextDocument(REQUEST_IMPORT_WORLD));
        }

        @JavascriptInterface
        public void exportController(String name, String content) {
            runOnUiThread(() -> createTextDocument(name, content, ".controller", REQUEST_EXPORT_CONTROLLER));
        }

        @JavascriptInterface
        public void importController() {
            runOnUiThread(() -> openTextDocument(REQUEST_IMPORT_CONTROLLER));
        }

        @JavascriptInterface
        public void startHosting(String worldJson) {
            runOnUiThread(() -> runWithNearbyPermission(() -> startLanHost(worldJson)));
        }

        @JavascriptInterface
        public void findLanRooms() {
            runOnUiThread(() -> runWithNearbyPermission(MainActivity.this::findLanRoomsInternal));
        }

        @JavascriptInterface
        public void joinLanRoom(String host, int port, String playerName) {
            runOnUiThread(() -> runWithNearbyPermission(() -> new Thread(() -> joinLanRoomInternal(host, port, playerName), "ogame-lan-join").start()));
        }

        @JavascriptInterface
        public void publishState(String json) {
            publishLocalState(json);
        }

        @JavascriptInterface
        public void publishWorld(String json) {
            publishWorldSnapshot(json);
        }

        @JavascriptInterface
        public void publishChat(String json) {
            publishChatMessage(json);
        }

        @JavascriptInterface
        public void stopLan() {
            runOnUiThread(MainActivity.this::stopLanInternal);
        }
    }


    private void runWithNearbyPermission(Runnable action) {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.NEARBY_WIFI_DEVICES)
                != PackageManager.PERMISSION_GRANTED) {
            pendingLanAction = action;
            requestPermissions(
                    new String[]{android.Manifest.permission.NEARBY_WIFI_DEVICES},
                    REQUEST_NEARBY_WIFI);
        } else {
            action.run();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NEARBY_WIFI) {
            Runnable action = pendingLanAction;
            pendingLanAction = null;
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (action != null) action.run();
            } else {
                postLanStatus("error", "Nearby devices permission is required for Wi-Fi multiplayer");
            }
        }
    }

    private void createTextDocument(String name, String content, String extension, int requestCode) {
        pendingText = content == null ? "" : content;
        String safe = name == null ? "world" : name.replaceAll("[^A-Za-z0-9_-]", "_");
        if (safe.isEmpty()) safe = "world";
        pendingName = safe.endsWith(extension) ? safe : safe + extension;
        pendingExportRequest = requestCode;

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(Intent.EXTRA_TITLE, pendingName);
        startActivityForResult(intent, requestCode);
    }

    private void openTextDocument(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"application/octet-stream", "application/json", "text/plain"});
        startActivityForResult(intent, requestCode);
    }

    private void startLanHost(String initialWorld) {
        stopLanInternal();
        roomWorld = initialWorld;
        hostState = "{\"id\":\"" + localId + "\",\"name\":\"Host\",\"x\":0,\"z\":0}";
        new Thread(() -> {
            try {
                ServerSocket server = new ServerSocket(0);
                serverSocket = server;
                int port = server.getLocalPort();
                acceptThread = new Thread(() -> {
                    while (!server.isClosed()) {
                        try {
                            Socket socket = server.accept();
                            ClientSession session = new ClientSession(socket);
                            clients.add(session);
                            sendSnapshot(session, true);
                            session.start();
                        } catch (Exception e) {
                            if (!server.isClosed()) postLanStatus("error", "Connection failed");
                        }
                    }
                }, "ogame-lan-accept");
                acceptThread.start();

                NsdServiceInfo service = new NsdServiceInfo();
                service.setServiceName("OGame-" + localId.substring(0, 5));
                service.setServiceType(SERVICE_TYPE);
                service.setPort(port);
                registrationListener = new NsdManager.RegistrationListener() {
                    @Override public void onRegistrationFailed(NsdServiceInfo s, int error) {
                        postLanStatus("error", "Could not publish room");
                    }
                    @Override public void onServiceRegistered(NsdServiceInfo s) {
                        registeredServiceName = s.getServiceName();
                        postLanStatus("hosting", registeredServiceName);
                    }
                    @Override public void onServiceUnregistered(NsdServiceInfo s) {
                        postLanStatus("offline", "");
                    }
                    @Override public void onUnregistrationFailed(NsdServiceInfo s, int error) {
                        postLanStatus("error", "Could not close room");
                    }
                };
                nsd.registerService(service, NsdManager.PROTOCOL_DNS_SD, registrationListener);
            } catch (Exception e) {
                postLanStatus("error", "Could not start local room");
            }
        }, "ogame-lan-host").start();
    }

    private void findLanRoomsInternal() {
        if (nsd == null) {
            postRooms(new JSONArray());
            postLanStatus("error", "Network discovery unavailable");
            return;
        }
        discovered.clear();
        stopDiscovery();
        discoveryListener = new NsdManager.DiscoveryListener() {
            @Override public void onDiscoveryStarted(String type) { postLanStatus("searching", ""); }
            @Override public void onServiceFound(NsdServiceInfo service) {
                if (!SERVICE_TYPE.equals(service.getServiceType())) return;
                if (service.getServiceName().equals(registeredServiceName)) return;
                nsd.resolveService(service, new NsdManager.ResolveListener() {
                    @Override public void onResolveFailed(NsdServiceInfo failed, int error) {}
                    @Override public void onServiceResolved(NsdServiceInfo resolved) {
                        InetAddress address = resolved.getHost();
                        if (address == null) return;
                        discovered.put(resolved.getServiceName(), resolved);
                        publishRooms();
                    }
                });
            }
            @Override public void onServiceLost(NsdServiceInfo service) {
                discovered.remove(service.getServiceName());
                publishRooms();
            }
            @Override public void onDiscoveryStopped(String type) {}
            @Override public void onStartDiscoveryFailed(String type, int error) {
                postLanStatus("error", "Could not scan Wi-Fi");
                stopDiscovery();
            }
            @Override public void onStopDiscoveryFailed(String type, int error) {
                stopDiscovery();
            }
        };
        try {
            nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener);
        } catch (Exception e) {
            postLanStatus("error", "Could not scan Wi-Fi");
        }
    }

    private void publishRooms() {
        JSONArray array = new JSONArray();
        for (NsdServiceInfo service : discovered.values()) {
            try {
                JSONObject room = new JSONObject();
                room.put("name", service.getServiceName());
                room.put("host", service.getHost() == null ? "" : service.getHost().getHostAddress());
                room.put("port", service.getPort());
                array.put(room);
            } catch (Exception ignored) {}
        }
        postRooms(array);
    }

    private void joinLanRoomInternal(String host, int port, String playerName) {
        stopLanInternal();
        try {
            Socket socket = new Socket();
            socket.connect(new java.net.InetSocketAddress(host, port), 6000);
            outgoingSocket = socket;
            outgoingWriter = new PrintWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8), true);
            postLanStatus("connected", host);
            outgoingReader = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        socket.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        postSnapshot(line);
                    }
                } catch (Exception ignored) {
                } finally {
                    if (outgoingSocket == socket) {
                        outgoingSocket = null;
                        outgoingWriter = null;
                        postLanStatus("offline", "");
                    }
                }
            }, "ogame-lan-reader");
            outgoingReader.start();
        } catch (Exception e) {
            postLanStatus("error", "Could not join this room");
        }
    }

    private class ClientSession {
        final Socket socket;
        final PrintWriter writer;
        volatile String state = "{}";
        Thread readerThread;

        ClientSession(Socket socket) throws Exception {
            this.socket = socket;
            this.writer = new PrintWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        void start() {
            readerThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        socket.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) handleClientLine(this, line);
                } catch (Exception ignored) {
                } finally {
                    clients.remove(this);
                    try { socket.close(); } catch (Exception ignored) {}
                    broadcastSnapshot(false);
                }
            }, "ogame-lan-peer");
            readerThread.start();
        }

        synchronized void send(String line) {
            writer.println(line);
            if (writer.checkError()) {
                try { socket.close(); } catch (Exception ignored) {}
            }
        }
    }

    private void handleClientLine(ClientSession client, String line) {
        try {
            if (line.length() > 300000) return;
            JSONObject message = new JSONObject(line);
            String type = message.optString("type", "");
            if ("state".equals(type)) {
                JSONObject state = message.optJSONObject("data");
                if (state != null) client.state = state.toString();
                broadcastSnapshot(false);
            } else if ("world".equals(type)) {
                JSONObject world = message.optJSONObject("world");
                if (world != null) {
                    roomWorld = world.toString();
                    broadcastSnapshot(true);
                }
            } else if ("chat".equals(type)) {
                JSONObject chat = message.optJSONObject("data");
                if (chat != null) broadcastChat(chat);
            }
        } catch (Exception ignored) {}
    }

    private void publishLocalState(String json) {
        if (json == null || json.length() > 16000) return;
        try {
            JSONObject message = new JSONObject();
            message.put("type", "state");
            message.put("data", new JSONObject(json));
            if (serverSocket != null && !serverSocket.isClosed()) {
                hostState = message.getJSONObject("data").toString();
                broadcastSnapshot(false);
            } else {
                PrintWriter writer = outgoingWriter;
                if (writer != null) {
                    synchronized (writer) { writer.println(message.toString()); }
                }
            }
        } catch (Exception ignored) {}
    }

    private void publishChatMessage(String json) {
        if (json == null || json.length() > 5000) return;
        try {
            JSONObject chat = new JSONObject(json);
            ServerSocket server = serverSocket;
            if (server != null && !server.isClosed()) {
                broadcastChat(chat);
            } else {
                PrintWriter writer = outgoingWriter;
                if (writer != null) {
                    JSONObject message = new JSONObject();
                    message.put("type", "chat");
                    message.put("data", chat);
                    synchronized (writer) { writer.println(message.toString()); }
                }
            }
        } catch (Exception ignored) {}
    }

    private void broadcastChat(JSONObject chat) {
        try {
            JSONObject packet = new JSONObject();
            packet.put("type", "chat");
            packet.put("data", chat);
            String line = packet.toString();
            for (ClientSession client : clients) client.send(line);
            postSnapshot(line);
        } catch (Exception ignored) {}
    }

    private void publishWorldSnapshot(String json) {
        if (json == null || json.length() > 300000) return;
        try {
            JSONObject message = new JSONObject();
            message.put("type", "world");
            message.put("world", new JSONObject(json));
            if (serverSocket != null && !serverSocket.isClosed()) {
                roomWorld = message.getJSONObject("world").toString();
                broadcastSnapshot(true);
            } else {
                PrintWriter writer = outgoingWriter;
                if (writer != null) {
                    synchronized (writer) { writer.println(message.toString()); }
                }
            }
        } catch (Exception ignored) {}
    }

    private void broadcastSnapshot(boolean includeWorld) {
        String line = makeSnapshot(includeWorld);
        for (ClientSession client : clients) client.send(line);
        postSnapshot(line);
    }

    private void sendSnapshot(ClientSession client, boolean includeWorld) {
        client.send(makeSnapshot(includeWorld));
    }

    private String makeSnapshot(boolean includeWorld) {
        try {
            JSONObject snapshot = new JSONObject();
            snapshot.put("type", "snapshot");
            snapshot.put("host", new JSONObject(hostState));
            JSONArray peers = new JSONArray();
            for (ClientSession client : clients) {
                try {
                    JSONObject peer = new JSONObject(client.state);
                    if (!peer.optString("id", "").isEmpty()) peers.put(peer);
                } catch (Exception ignored) {}
            }
            snapshot.put("peers", peers);
            if (includeWorld && roomWorld != null) {
                try { snapshot.put("world", new JSONObject(roomWorld)); } catch (Exception ignored) {}
            }
            return snapshot.toString();
        } catch (Exception e) {
            return "{\"type\":\"snapshot\",\"peers\":[]}";
        }
    }

    private void postSnapshot(String json) {
        if (web == null) return;
        String quoted = JSONObject.quote(json);
        runOnUiThread(() -> {
            if (web != null) web.evaluateJavascript("window.onLanSnapshot && window.onLanSnapshot(" + quoted + ")", null);
        });
    }

    private void postRooms(JSONArray rooms) {
        if (web == null) return;
        String quoted = JSONObject.quote(rooms.toString());
        runOnUiThread(() -> {
            if (web != null) web.evaluateJavascript("window.onLanRooms && window.onLanRooms(" + quoted + ")", null);
        });
    }

    private void postLanStatus(String state, String detail) {
        if (web == null) return;
        String quotedState = JSONObject.quote(state);
        String quotedDetail = JSONObject.quote(detail == null ? "" : detail);
        runOnUiThread(() -> {
            if (web != null) web.evaluateJavascript(
                    "window.onLanStatus && window.onLanStatus(" + quotedState + "," + quotedDetail + ")", null);
        });
    }

    private void stopDiscovery() {
        if (nsd != null && discoveryListener != null) {
            try { nsd.stopServiceDiscovery(discoveryListener); } catch (Exception ignored) {}
            discoveryListener = null;
        }
    }

    private void stopLanInternal() {
        stopDiscovery();
        if (nsd != null && registrationListener != null) {
            try { nsd.unregisterService(registrationListener); } catch (Exception ignored) {}
            registrationListener = null;
        }
        registeredServiceName = null;
        ServerSocket server = serverSocket;
        serverSocket = null;
        if (server != null) try { server.close(); } catch (Exception ignored) {}
        for (ClientSession client : clients) {
            try { client.socket.close(); } catch (Exception ignored) {}
        }
        clients.clear();
        Socket outgoing = outgoingSocket;
        outgoingSocket = null;
        outgoingWriter = null;
        if (outgoing != null) try { outgoing.close(); } catch (Exception ignored) {}
        roomWorld = null;
        postLanStatus("offline", "");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        boolean isExport = requestCode == REQUEST_EXPORT_WORLD || requestCode == REQUEST_EXPORT_CONTROLLER;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (isExport && web != null) {
                String callback = requestCode == REQUEST_EXPORT_CONTROLLER
                        ? "window.onControllerExportResult(false)"
                        : "window.onWorldExportResult(false)";
                web.evaluateJavascript(callback, null);
            }
            return;
        }

        Uri uri = data.getData();
        if (isExport) {
            boolean success = false;
            try (OutputStream output = getContentResolver().openOutputStream(uri, "w")) {
                if (output != null) {
                    output.write((pendingText == null ? "" : pendingText)
                            .getBytes(StandardCharsets.UTF_8));
                    output.flush();
                    success = true;
                }
            } catch (Exception ignored) { success = false; }
            pendingText = null;
            if (web != null) {
                String callback = requestCode == REQUEST_EXPORT_CONTROLLER
                        ? "window.onControllerExportResult(" + success + ")"
                        : "window.onWorldExportResult(" + success + ")";
                web.evaluateJavascript(callback, null);
            }
        } else if (requestCode == REQUEST_IMPORT_WORLD || requestCode == REQUEST_IMPORT_CONTROLLER) {
            try (InputStream input = getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                if (input == null) throw new IllegalStateException("Unable to open file");
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) bytes.write(buffer, 0, count);
                String content = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
                String quoted = JSONObject.quote(content);
                if (web != null) {
                    String callback = requestCode == REQUEST_IMPORT_CONTROLLER
                            ? "window.receiveControllerFile(" + quoted + ")"
                            : "window.receiveWorldFile(" + quoted + ")";
                    web.evaluateJavascript(callback, null);
                }
            } catch (Exception ignored) {
                if (web != null) {
                    String callback = requestCode == REQUEST_IMPORT_CONTROLLER
                            ? "window.receiveControllerFile('invalid')"
                            : "window.receiveWorldFile('invalid')";
                    web.evaluateJavascript(callback, null);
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

    @Override protected void onPause() { super.onPause(); if (web != null) web.onPause(); }
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }

    @Override
    protected void onDestroy() {
        stopLanInternal();
        if (web != null) {
            web.removeJavascriptInterface("NativeBridge");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}