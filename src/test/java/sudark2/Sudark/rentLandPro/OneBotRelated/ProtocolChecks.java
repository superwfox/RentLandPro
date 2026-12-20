package sudark2.Sudark.rentLandPro.OneBotRelated;

import com.google.gson.JsonParser;

public final class ProtocolChecks {
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }

    public static void main(String[] args) {
        var frame = JsonParser.parseString("""
                {"event":"GROUP_MESSAGE_CREATE","user_id":10001,"user_openid":"U","data":{"id":"MSG",
                "group_openid":"G","author":{"member_openid":"M"},"content":"我的领地",
                "message_scene":{"ext":[{"other":"x"},{"msg_idx":"INDEX"}]}}}
                """).getAsJsonObject();
        var message = QQProtocol.parse(frame);
        check(message.userOpenId().equals("U"));
        check(message.target().equals("G"));
        var reply = QQProtocol.send("group", "G", "§e收到", message, 2);
        check(reply.get("action").getAsString().equals("send"));
        check(!reply.has("token"));
        check(reply.get("msg_id").getAsString().equals("MSG"));
        check(reply.get("msg_seq").getAsInt() == 2);
        check(reply.get("content").getAsString().equals("收到"));
        check(reply.getAsJsonObject("message_reference").get("message_id").getAsString().equals("INDEX"));
        check(!QQProtocol.send("private", "uid:10001", "通知", message, 1).has("msg_id"));
        check(!message.isOperator(java.util.Set.of(10001L)));
        check(!QQProtocol.send("group", "OTHER", "通知", message, 1).has("msg_id"));
        frame.addProperty("binding_error", "conflict");
        check(QQProtocol.parse(frame).userOpenId().isEmpty());
        check(QQProtocol.parse(frame).userId() == null);
        frame.remove("binding_error");
        frame.remove("user_openid");
        frame.addProperty("event", "GROUP_AT_MESSAGE_CREATE");
        frame.addProperty("user_id", 10003);
        check(QQProtocol.parse(frame).userOpenId().isEmpty());
        check(QQProtocol.parse(frame).userId() == 10003);
        check(QQProtocol.identityPrompt(QQProtocol.parse(frame)) == null);
        frame.add("user_id", com.google.gson.JsonNull.INSTANCE);
        var prompt = QQProtocol.identityPrompt(QQProtocol.parse(frame));
        check(prompt.get("action").getAsString().equals("askForIdentity"));
        check(prompt.get("group_openid").getAsString().equals("G"));
        check(prompt.get("msg_id").getAsString().equals("MSG"));
        frame.addProperty("binding_error", "conflict");
        check(QQProtocol.identityPrompt(QQProtocol.parse(frame)) == null);
        frame.remove("binding_error");
        frame.getAsJsonObject("data").addProperty("content", "领地列表");
        check(QQProtocol.identityPrompt(QQProtocol.parse(frame)) == null);
        frame.getAsJsonObject("data").addProperty("content", "我的领地");
        frame.remove("user_id");
        check(QQProtocol.identityPrompt(QQProtocol.parse(frame)) == null);
        frame.getAsJsonObject("data").addProperty("group_openid", 123);
        check(QQProtocol.parse(frame) == null);
        var directFrame = JsonParser.parseString("""
                {"event":"C2C_MESSAGE_CREATE","user_id":10001,"user_openid":"U",
                "data":{"id":"P","author":{"id":"U"},"content":"同意 1"}}
                """).getAsJsonObject();
        var direct = QQProtocol.parse(directFrame);
        check(direct.scene().equals("private") && direct.userOpenId().equals("U"));
        var privateReply = QQProtocol.send("private", direct.target(), "收到", direct, 1);
        check(privateReply.get("user_id").getAsJsonPrimitive().isNumber());
        check(!privateReply.has("user_openid"));
        directFrame.addProperty("user_id", 10004);
        var merged = QQProtocol.parse(directFrame);
        check(merged.userOpenId().equals(direct.userOpenId()));
        check(QQProtocol.send("private", merged.target(), "收到", merged, 1).get("user_id").getAsLong() == 10004);
        directFrame.addProperty("binding_error", "conflict");
        check(QQProtocol.parse(directFrame) == null);
        directFrame.remove("binding_error");
        directFrame.add("user_id", com.google.gson.JsonNull.INSTANCE);
        var unbound = QQProtocol.parse(directFrame);
        check(unbound.userId() == null && unbound.target().equals("U"));
        var unboundReply = QQProtocol.send("private", unbound.target(), "收到", unbound, 1);
        check(unboundReply.get("user_openid").getAsString().equals("U"));
        check(!unboundReply.has("user_id") && unboundReply.has("msg_id"));
        directFrame.addProperty("user_id", "10004");
        directFrame.remove("user_openid");
        check(QQProtocol.parse(directFrame) == null);
        check(direct.isOperator(java.util.Set.of(10001L)));
        check(!merged.isOperator(java.util.Set.of(10001L)));
        check(!unbound.isOperator(java.util.Set.of(10001L)));
        var notice = QQProtocol.send("private", "uid:10004", "通知", null, 1);
        check(notice.get("user_id").getAsJsonPrimitive().isNumber() && !notice.has("user_openid"));
        var bindings = sudark2.Sudark.rentLandPro.File.CourierCSVLoader.parse(java.util.List.of(
                "null,Old,10001,0,0", "null,Player,10001,0,0,user_id",
                "null,Duplicate,10002,0,0,user_id", "null,Other,10002,0,0,user_id"));
        check(bindings.byName().equals(java.util.Map.of("Player", "uid:10001")));
        check(bindings.byUid().equals(java.util.Map.of("uid:10001", "Player")));
        check(QQProtocol.parse(JsonParser.parseString("{}").getAsJsonObject()) == null);
        System.out.println("ProtocolChecks passed");
    }
}
