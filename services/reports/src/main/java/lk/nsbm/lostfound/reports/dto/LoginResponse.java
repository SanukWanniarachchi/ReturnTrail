package lk.nsbm.lostfound.reports.dto;

public class LoginResponse {

    private String accessToken;
    private String tokenType;
    private UserInfo user;

    public LoginResponse(String accessToken, String tokenType, UserInfo user) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.user = user;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public UserInfo getUser() {
        return user;
    }

    public static class UserInfo {

        private String id;
        private String displayName;

        public UserInfo(String id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }

        public String getId() {
            return id;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}

