package ru.lesson8b.schedule;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Minimal Supabase REST/Auth client. The publishable key is public; RLS protects writes. */
public final class SupabaseClient {
    public static final String PROJECT_URL = "https://ggmwrekogdyxryfmugkw.supabase.co";
    public static final String PUBLISHABLE_KEY = "sb_publishable_n-mWAIWgJVPJwdlVANlQgQ_cyG9F7lG";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private SupabaseClient() {}

    public interface Callback<T> {
        void onSuccess(T value);
        void onError(String message);
    }

    private static JSONObject request(String path, String method, String accessToken, JSONObject body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(PROJECT_URL + path).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(15000);
        c.setReadTimeout(15000);
        c.setRequestProperty("apikey", PUBLISHABLE_KEY);
        c.setRequestProperty("Accept", "application/json");
        if (accessToken != null && !accessToken.isEmpty())
            c.setRequestProperty("Authorization", "Bearer " + accessToken);
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = c.getOutputStream()) { out.write(bytes); }
        }
        int status = c.getResponseCode();
        InputStream stream = status >= 200 && status < 300 ? c.getInputStream() : c.getErrorStream();
        StringBuilder text = new StringBuilder();
        if (stream != null) {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) text.append(line);
            }
        }
        c.disconnect();
        if (status < 200 || status >= 300)
            throw new Exception("Supabase (" + status + "): " + text);
        String raw = text.toString();
        if (raw.isEmpty()) return new JSONObject();
        if (raw.startsWith("[")) {
            JSONObject wrapper = new JSONObject();
            wrapper.put("data", new JSONArray(raw));
            return wrapper;
        }
        return new JSONObject(raw);
    }

    private static void run(Work work, Callback<JSONObject> callback) {
        IO.execute(() -> {
            try {
                JSONObject result = work.run();
                MAIN.post(() -> callback.onSuccess(result));
            } catch (Exception e) {
                String message = e.getMessage() == null ? "Не удалось связаться с сервером" : e.getMessage();
                MAIN.post(() -> callback.onError(message));
            }
        });
    }

    private interface Work { JSONObject run() throws Exception; }


    public static void validateAdminPin(String pin, Callback<Boolean> callback) {
        run(() -> request("/rest/v1/rpc/admin_validate_pin", "POST", null,
                new JSONObject().put("p_pin", pin)), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optBoolean("valid", false));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void sendAdminNotification(String pin, String title, String message,
                                              Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_send_notification", "POST", null,
                new JSONObject().put("p_pin", pin).put("p_title", title).put("p_message", message)), callback);
    }

    public static void fetchDeviceNotifications(String deviceId, long afterId, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/device_fetch_notifications", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_after_id", afterId)),
                new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void chatSetProfile(String deviceId, String name, String avatarData, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/chat_set_profile", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_name", name)
                        .put("p_avatar_data", avatarData == null ? JSONObject.NULL : avatarData)), callback);
    }

    public static void chatUpdateProfile(String deviceId, String name, String nameColor, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/chat_update_profile", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_name", name)
                        .put("p_name_color", nameColor)), callback);
    }

    public static void chatSendMessage(String deviceId, String message, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/chat_send_message_v2", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_message", message).put("p_reply_to_id", JSONObject.NULL)), callback);
    }

    public static void chatFetchMessages(String deviceId, long afterId, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/chat_fetch_messages_v2", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_after_id", afterId)),
                new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void chatFetchOlderMessages(String deviceId, long beforeId, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/chat_fetch_older_messages", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_before_id", beforeId)),
                new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void chatSendReply(String deviceId, String message, long replyToId, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/chat_send_message_v2", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_message", message)
                        .put("p_reply_to_id", replyToId > 0 ? Long.valueOf(replyToId) : JSONObject.NULL)), callback);
    }

    public static void chatToggleReaction(String deviceId, long messageId, String reaction, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/chat_toggle_reaction", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_message_id", messageId)
                        .put("p_reaction", reaction)), callback);
    }

    public static void chatEditMessage(String deviceId, long messageId, String message, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/chat_edit_message", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_message_id", messageId)
                        .put("p_message", message)), callback);
    }

    public static void chatDeleteMessage(String deviceId, long messageId, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/chat_delete_message", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_message_id", messageId)), callback);
    }

    public static void chatPinMessage(String pin, long messageId, boolean pinned, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_pin_chat_message", "POST", null,
                new JSONObject().put("p_pin", pin).put("p_message_id", messageId)
                        .put("p_pinned", pinned)), callback);
    }

    public static void updateProfileStyle(String deviceId, String frame, String status, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/chat_update_profile_style", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_frame", frame)
                        .put("p_status", status)), callback);
    }

    public static void fetchProfile(String deviceId, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/device_get_profile", "POST", null,
                new JSONObject().put("p_device_id", deviceId)), callback);
    }

    public static void fetchAchievements(String deviceId, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/device_get_achievements", "POST", null,
                new JSONObject().put("p_device_id", deviceId)), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void fetchNotificationsV2(String deviceId, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/device_fetch_notifications_v2", "POST", null,
                new JSONObject().put("p_device_id", deviceId)), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void markNotificationRead(String deviceId, long notificationId, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/device_mark_notification_read", "POST", null,
                new JSONObject().put("p_device_id", deviceId).put("p_notification_id", notificationId)), callback);
    }

    public static void markAllNotificationsRead(String deviceId, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/device_mark_all_notifications_read", "POST", null,
                new JSONObject().put("p_device_id", deviceId)), callback);
    }

    public static void updateLessonStatus(String pin, String lessonId, boolean cancelled, String replacement, String note, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_update_lesson_status", "POST", null,
                new JSONObject().put("p_pin", pin).put("p_lesson_id", lessonId)
                        .put("p_is_cancelled", cancelled)
                        .put("p_replacement_subject", replacement == null ? JSONObject.NULL : replacement)
                        .put("p_note", note == null ? JSONObject.NULL : note)), callback);
    }

    public static void fetchDeviceAnalytics(String pin, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_device_analytics", "POST", null,
                new JSONObject().put("p_pin", pin)), callback);
    }

    public static void setChatRole(String pin, String deviceId, String role, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_set_chat_role", "POST", null,
                new JSONObject().put("p_pin", pin).put("p_device_id", deviceId)
                        .put("p_role", role)), callback);
    }

    public static void setChatAdmin(String pin, String deviceId, boolean isAdmin, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_set_chat_admin", "POST", null,
                new JSONObject().put("p_pin", pin).put("p_device_id", deviceId)
                        .put("p_is_admin", isAdmin)), callback);
    }

    public static void registerDevice(String id, String name, String manufacturer,
                                      String model, String version, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/device_ping", "POST", null,
                new JSONObject().put("p_device_id", id).put("p_device_name", name)
                        .put("p_manufacturer", manufacturer).put("p_model", model)
                        .put("p_app_version", version)), callback);
    }

    public static void fetchAdminDevices(String pin, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/admin_fetch_devices", "POST", null,
                new JSONObject().put("p_pin", pin)), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void setDeviceBan(String pin, String deviceId, boolean banned,
                                    String reason, Callback<JSONObject> callback) {
        setDeviceBan(pin, deviceId, banned, reason, null, callback);
    }

    public static void setDeviceBan(String pin, String deviceId, boolean banned,
                                    String reason, String bannedUntil, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_set_device_ban", "POST", null,
                new JSONObject().put("p_pin", pin).put("p_device_id", deviceId)
                        .put("p_banned", banned).put("p_reason", reason)
                        .put("p_banned_until", bannedUntil == null ? JSONObject.NULL : bannedUntil)), callback);
    }

    public static void fetchAdminAudit(String pin, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/admin_fetch_audit", "POST", null,
                new JSONObject().put("p_pin", pin)), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void fetchAdminStats(String pin, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_dashboard_stats", "POST", null,
                new JSONObject().put("p_pin", pin)), callback);
    }

    public static void fetchAdminSchedule(String pin, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/admin_fetch_schedule", "POST", null,
                new JSONObject().put("p_pin", pin)), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void fetchAdminHistory(String pin, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/rpc/admin_fetch_history", "POST", null,
                new JSONObject().put("p_pin", pin)), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void updateAdminLesson(String pin, int weekday, int number, String subject,
                                         String startsAt, String endsAt, Callback<JSONObject> callback) {
        run(() -> request("/rest/v1/rpc/admin_update_lesson", "POST", null,
                new JSONObject().put("p_pin", pin).put("p_weekday", weekday)
                        .put("p_lesson_number", number).put("p_subject", subject)
                        .put("p_starts_at", startsAt).put("p_ends_at", endsAt)), callback);
    }

    public static void signIn(String email, String password, Callback<JSONObject> callback) {
        run(() -> {
            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("password", password);
            return request("/auth/v1/token?grant_type=password", "POST", null, body);
        }, callback);
    }

    public static void fetchSchedule(String accessToken, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/schedule_lessons?select=*&order=weekday.asc,lesson_number.asc",
                "GET", accessToken, null), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void isAdmin(String accessToken, String userId, Callback<Boolean> callback) {
        run(() -> request("/rest/v1/admin_users?select=user_id&user_id=eq." + userId,
                "GET", accessToken, null), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                JSONArray rows = value.optJSONArray("data");
                callback.onSuccess(rows != null && rows.length() > 0);
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }

    public static void updateLesson(String accessToken, int weekday, int number,
                                    String subject, String startsAt, String endsAt,
                                    Callback<JSONObject> callback) {
        run(() -> {
            JSONObject body = new JSONObject();
            body.put("weekday", weekday);
            body.put("lesson_number", number);
            body.put("subject", subject);
            body.put("starts_at", startsAt);
            body.put("ends_at", endsAt);
            HttpURLConnection c = (HttpURLConnection) new URL(PROJECT_URL
                    + "/rest/v1/schedule_lessons?on_conflict=weekday,lesson_number").openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setDoOutput(true);
            c.setRequestProperty("apikey", PUBLISHABLE_KEY);
            c.setRequestProperty("Authorization", "Bearer " + accessToken);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Prefer", "resolution=merge-duplicates,return=representation");
            try (OutputStream out = c.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            int status = c.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? c.getInputStream() : c.getErrorStream();
            StringBuilder response = new StringBuilder();
            if (stream != null) try (BufferedReader r = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line; while ((line = r.readLine()) != null) response.append(line);
            }
            c.disconnect();
            if (status < 200 || status >= 300) throw new Exception("Supabase (" + status + "): " + response);
            return new JSONObject().put("response", response.toString());
        }, callback);
    }

    public static void fetchHistory(String accessToken, Callback<JSONArray> callback) {
        run(() -> request("/rest/v1/schedule_change_log?select=*&order=changed_at.desc&limit=50",
                "GET", accessToken, null), new Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject value) {
                callback.onSuccess(value.optJSONArray("data") == null ? new JSONArray() : value.optJSONArray("data"));
            }
            @Override public void onError(String message) { callback.onError(message); }
        });
    }
}
