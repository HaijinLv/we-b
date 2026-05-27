package com.haijin.graphics.graphicsapiserver.common;

// 彻底删除了 import lombok.Getter;

public enum ResultCode {

    SUCCESS(200, "操作成功"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "暂未登录或Token失效"),
    FORBIDDEN(403, "没有相关权限"),
    NOT_FOUND(404, "资源不存在"),
    FILE_UPLOAD_ERROR(422, "文件上传失败"),
    ERROR(500, "服务器内部系统异常"),
    USERNAME_EXISTS(409, "用户名已存在"),
    LOGIN_FAILED(401, "用户名或密码错误"),
    PROJECT_NAME_EXISTS(409, "同类型下项目名称已存在");

    private final Integer code;
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    // 手工生成的 Getter
    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}