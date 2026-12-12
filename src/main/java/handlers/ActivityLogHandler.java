package handlers;

import exceptions.InvalidInputException;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ActivityLogHandler {

    static final String LOGS_FILE = "Data/activity.txt";

    //It adds an encrypted activity entry without storing passwords in the message.
    static void addEntry(List<String> lines, String username, String password, String message) throws Exception {
        String timestamp = ZonedDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss XXX"));
        lines.add(SecurityHandler.encrypt(timestamp + " | " + message, password, username) + "," + username);
    }

    //It prepares the current session's activity for the same commit as a data change.
    static List<String> withSessionEntry(String message) throws Exception {
        List<String> lines = DataHandler.readLines(LOGS_FILE, true);
        if (message != null && UserSession.getUsername() != null) {
            addEntry(lines, UserSession.getUsername(), UserSession.getPassword(), message);
        }
        return lines;
    }

    //It saves a login or logout event for the current account.
    public static void record(String message) throws Exception {
        if (UserSession.getUsername() == null) throw new InvalidInputException("Please sign in again.");
        PasswordChangeHandler.commit(null, null, withSessionEntry(message));
    }

    //It reads the requested log only for its owner or the authenticated administrator.
    public static List<String> getActivity(String username) throws Exception {
        String actor = UserSession.getUsername();
        String password = UserSession.getPassword();
        String role = UserSession.getRole();
        if (actor == null || !(actor.equals(username) || "ADMIN".equals(role))) {
            throw new InvalidInputException("Access denied.");
        }
        List<String[]> users = DataHandler.loadUsers();
        PasswordChangeHandler.validateUsers(users);
        String[] session = users.stream().filter(row -> row[0].equals(actor) && row[2].equals(role)).findFirst()
                .orElseThrow(() -> new InvalidInputException("Please sign in again."));
        if (!SecurityHandler.verifyPassword(password, actor, session[1])) throw new InvalidInputException("Please sign in again.");
        String[] account = users.stream().filter(row -> row[0].equals(username)).findFirst()
                .orElseThrow(() -> new InvalidInputException("Account not found."));
        if (!actor.equals(username)) password = SecurityHandler.decrypt(account[3], password, actor);
        List<String> result = new ArrayList<>();
        for (String line : DataHandler.readLines(LOGS_FILE, false)) {
            String[] parts = line.split(",", -1);
            if (parts.length != 2) throw new IOException("Malformed activity record.");
            if (parts[1].equals(username)) result.add(SecurityHandler.decrypt(parts[0], password, username));
        }
        Collections.reverse(result);
        return result;
    }
}
