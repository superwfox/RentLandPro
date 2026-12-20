package sudark2.Sudark.rentLandPro.OneBotRelated;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class QQProtocol {
    public record Message(String scene, String target, Long userId, String userOpenId, String content,
                          String messageId, String reference, boolean unbound) {
        public boolean isOperator(java.util.Set<Long> operators) {
            return scene.equals("private") && userId != null && operators.contains(userId);
        }
    }

    public static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                ? value.getAsString() : "";
    }

    public static Message parse(JsonObject frame) {
        String event = string(frame, "event");
        boolean group = event.equals("GROUP_MESSAGE_CREATE") || event.equals("GROUP_AT_MESSAGE_CREATE");
        if (!group && !event.equals("C2C_MESSAGE_CREATE")) return null;
        if (!frame.has("data") || !frame.get("data").isJsonObject()) return null;
        JsonObject data = frame.getAsJsonObject("data");
        if (!data.has("author") || !data.get("author").isJsonObject()) return null;
        boolean bindingError = frame.has("binding_error") && !frame.get("binding_error").isJsonNull();
        Long userId = bindingError ? null : userId(frame);
        String user = bindingError ? "" : string(frame, "user_openid");
        if (!group && (bindingError || (userId == null && user.isBlank()))) return null;
        String target = group ? string(data, "group_openid") : userId == null ? user : Long.toString(userId);
        String id = string(data, "id");
        if (target.isBlank() || id.isBlank()) return null;
        String reference = "";
        if (data.has("message_scene") && data.get("message_scene").isJsonObject()) {
            JsonElement ext = data.getAsJsonObject("message_scene").get("ext");
            if (ext != null && ext.isJsonObject()) reference = string(ext.getAsJsonObject(), "msg_idx");
            if (ext != null && ext.isJsonArray()) {
                for (JsonElement item : ext.getAsJsonArray()) {
                    if (item.isJsonObject()) {
                        reference = string(item.getAsJsonObject(), "msg_idx");
                        if (!reference.isEmpty()) break;
                    }
                }
            }
        }
        boolean unbound = !bindingError && frame.has("user_id") && frame.get("user_id").isJsonNull();
        return new Message(group ? "group" : "private", target, userId, user, string(data, "content"), id, reference, unbound);
    }

    public static JsonObject identityPrompt(Message message) {
        if (!message.scene().equals("group") || !message.unbound()
                || !message.content().trim().equals("我的领地")) return null;
        JsonObject request = new JsonObject();
        request.addProperty("action", "askForIdentity");
        request.addProperty("group_openid", message.target());
        request.addProperty("msg_id", message.messageId());
        return request;
    }

    private static Long userId(JsonObject frame) {
        JsonElement value = frame.get("user_id");
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return null;
        try {
            long id = Long.parseLong(value.getAsString());
            return id > 0 ? id : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public static JsonObject send(String scene, String target, String content, Message reply, int sequence) {
        JsonObject request = new JsonObject();
        request.addProperty("action", "send");
        request.addProperty("scene", scene);
        boolean sameConversation = reply != null && reply.scene().equals(scene) && reply.target().equals(target);
        if (scene.equals("private") && !sameConversation) {
            if (!target.matches("uid:[1-9][0-9]{0,17}")) throw new IllegalArgumentException("Invalid UID target");
            request.addProperty("user_id", Long.parseLong(target.substring(4)));
        } else if (scene.equals("private") && reply.userId() != null) {
            request.addProperty("user_id", reply.userId());
        } else {
            request.addProperty(scene.equals("group") ? "group_openid" : "user_openid", target);
        }
        request.addProperty("content", content.replaceAll("(?i)§[0-9a-fk-or]", ""));
        if (sameConversation) {
            request.addProperty("type", "reply");
            request.addProperty("msg_id", reply.messageId());
            request.addProperty("msg_seq", sequence);
            if (!reply.reference().isBlank()) {
                JsonObject reference = new JsonObject();
                reference.addProperty("message_id", reply.reference());
                request.add("message_reference", reference);
            }
        }
        return request;
    }
}
