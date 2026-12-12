package handlers;

public class UserSession {

    private static String username;
    private static String password;
    private static String role;

    //It sets the current session's username, password, and role upon login.
    public static void startSession(String user, String userPassword, String userRole) {
        username = user;
        password = userPassword;
        role = userRole;
    }

    //It returns the logged-in user's username.
    public static String getUsername() {
        return username;
    }

    //It returns the logged-in user's password for in-memory encryption and decryption.
    public static String getPassword() {
        return password;
    }

    //It returns the logged-in user's role.
    public static String getRole() {
        return role;
    }

    //It clears the session data upon logout.
    public static void cleanSession() {
        username = null;
        password = null;
        role = null;
    }
}