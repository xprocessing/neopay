package com.neopay.util;

import java.util.HashMap;
import java.util.Map;

public class ResponseUtil {

    public static Map<String, Object> success() {
        return build(0, "success", null);
    }

    public static Map<String, Object> success(Object data) {
        return build(0, "success", data);
    }

    public static Map<String, Object> success(String msg, Object data) {
        return build(0, msg, data);
    }

    public static Map<String, Object> fail(int code, String msg) {
        return build(code, msg, null);
    }

    public static Map<String, Object> fail(int code, String msg, Object data) {
        return build(code, msg, data);
    }

    private static Map<String, Object> build(int code, String msg, Object data) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        if (data != null) {
            result.put("data", data);
        } else {
            result.put("data", new HashMap<>());
        }
        return result;
    }

    // 错误码常量（与文档完全一致）
    public static final int SUCCESS = 0;
    public static final int SIGN_FAIL = 1001;
    public static final int TIMESTAMP_EXPIRED = 1002;
    public static final int NONCE_REPLAY = 1003;
    public static final int PRODUCT_NOT_FOUND = 1004;
    public static final int ORDER_NOT_FOUND = 2001;
    public static final int ORDER_PAID = 2002;
    public static final int PARAM_INVALID = 3001;
    public static final int NOTIFY_SIGN_FAIL = 4001;
    public static final int NOTIFY_IP_INVALID = 4002;
    public static final int SERVER_ERROR = 5000;
    public static final int PAY_CONFIG_DISABLED = 6001;
}
