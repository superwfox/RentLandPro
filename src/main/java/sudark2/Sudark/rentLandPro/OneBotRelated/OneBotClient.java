package sudark2.Sudark.rentLandPro.OneBotRelated;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import sudark2.Sudark.rentLandPro.File.ConfigManager;

import java.net.URI;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static sudark2.Sudark.rentLandPro.RentLandPro.get;

public class OneBotClient extends WebSocketClient {
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "RentLandPro-QQBot");
        thread.setDaemon(true);
        return thread;
    });
    private final ConcurrentHashMap<String, Long> pending = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();
    private volatile boolean authenticated;
    private volatile boolean stopped;
    private String authId;

    public OneBotClient(URI serverUri) {
        super(serverUri);
        timer.scheduleAtFixedRate(() -> {
            long now = System.currentTimeMillis();
            pending.forEach((id, started) -> {
                if (now - started > 15000 && pending.remove(id, started)) {
                    get().getLogger().warning("QQBotUtil 请求超时，未自动重发: " + id);
                }
            });
        }, 5, 5, TimeUnit.SECONDS);
    }

    @Override
    public void onOpen(ServerHandshake handshake) {
        authenticated = false;
        authId = "auth-" + ids.incrementAndGet();
        JsonObject auth = new JsonObject();
        auth.addProperty("id", authId);
        auth.addProperty("action", "auth");
        auth.addProperty("token", ConfigManager.wsToken);
        send(auth.toString());
        timer.schedule(() -> {
            if (!authenticated && isOpen()) close();
        }, 8, TimeUnit.SECONDS);
    }

    @Override
    public void onMessage(String raw) {
        try {
            JsonObject frame = JsonParser.parseString(raw).getAsJsonObject();
            String id = QQProtocol.string(frame, "id");
            if (id.equals(authId)) {
                authenticated = frame.has("ok") && frame.get("ok").getAsBoolean();
                if (!authenticated) {
                    stopped = true;
                    get().getLogger().warning("QQBotUtil 认证失败；检查 ws_token 后重启插件");
                    close();
                } else {
                    get().getLogger().info("QQBotUtil 已认证");
                }
                return;
            }
            if (!authenticated) return;
            if (pending.remove(id) != null) {
                if (!frame.has("ok") || !frame.get("ok").getAsBoolean()) {
                    get().getLogger().warning("QQBotUtil 发送失败: " + id + "；请检查平台权限、额度和回复时限");
                }
                return;
            }
            QQProtocol.Message message = QQProtocol.parse(frame);
            if (message != null) OneBotHandler.handle(message);
        } catch (RuntimeException exception) {
            get().getLogger().warning("忽略无效 QQBotUtil 帧");
        }
    }

    public synchronized void sendRequest(JsonObject request) {
        if (!authenticated || !isOpen() || stopped) {
            get().getLogger().warning("QQBotUtil 未认证或未连接，消息未发送");
            return;
        }
        String id = "send-" + ids.incrementAndGet();
        request.addProperty("id", id);
        pending.put(id, System.currentTimeMillis());
        try {
            send(request.toString());
        } catch (RuntimeException exception) {
            pending.remove(id);
            get().getLogger().warning("QQBotUtil 消息发送失败，未自动重发");
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        authenticated = false;
        if (!pending.isEmpty()) get().getLogger().warning("QQBotUtil 断开，未确认消息不会重发");
        pending.clear();
        if (!stopped && !timer.isShutdown()) timer.schedule(() -> {
            if (!stopped) reconnect();
        }, 5, TimeUnit.SECONDS);
    }

    @Override
    public void onError(Exception exception) {
        get().getLogger().warning("QQBotUtil WebSocket 连接异常");
    }

    public void shutdown() {
        stopped = true;
        authenticated = false;
        timer.shutdownNow();
        close();
    }
}
