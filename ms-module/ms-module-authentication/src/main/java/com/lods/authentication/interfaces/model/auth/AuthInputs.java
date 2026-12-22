package com.lods.authentication.interfaces.model.auth;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 认证能力的接口输入值对象。
 */
public final class AuthInputs {

    private AuthInputs() {
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Guest {

        private String clientIp;
        private String userAgent;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Login {

        private String username;
        private String password;
        private String clientIp;
        private String userAgent;

        public static Login from(LoginRequest request, String clientIp, String userAgent) {
            return new Login(request.getUsername(), request.getPassword(), clientIp, userAgent);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Refresh {

        private String refreshToken;
        private String clientIp;
        private String userAgent;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Authenticated {

        private WebActor actor;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WsTicket {

        private WebActor actor;
        private String clientIp;
        private String userAgent;
    }
}
