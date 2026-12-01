package api;

public final class DatabaseSession {
    private static String accessToken;
    private static String refreshToken;
    private static String userId;
    private static long expiresAtEpochSec;

    public static void set(String access, String refresh, String uid, long expiresInSec) {
        accessToken = access;
        refreshToken = refresh;
        userId = uid;
        expiresAtEpochSec = System.currentTimeMillis() / 1000 + expiresInSec;
    }

    public static void clear() { accessToken = refreshToken = userId = null; }
    public static String accessToken()  { return accessToken; }
    public static String refreshToken() { return refreshToken; }
    public static String userId()       { return userId; }
    public static boolean isExpiringSoon() {
        return System.currentTimeMillis() / 1000 > expiresAtEpochSec - 60;
    }
}
