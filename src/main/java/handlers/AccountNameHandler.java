package handlers;

import exceptions.InvalidInputException;
import java.util.List;

public class AccountNameHandler {

    //It changes a login name and re-encrypts all records tied to the old name.
    public static void renameAccount(String username, String newName) throws Exception {
        if (!"ADMIN".equals(UserSession.getRole())) throw new InvalidInputException("Administrator access only.");
        String adminName = UserSession.getUsername();
        String adminPass = UserSession.getPassword();
        List<String[]> users = DataHandler.loadUsers();
        PasswordChangeHandler.validateUsers(users);
        String[] admin = users.stream().filter(row -> row[0].equals(adminName) && row[2].equals("ADMIN"))
                .findFirst().orElseThrow(() -> new InvalidInputException("Please sign in again."));
        if (!SecurityHandler.verifyPassword(adminPass, adminName, admin[1])) throw new InvalidInputException("Please sign in again.");
        newName = newName.trim();
        if (!newName.matches("^[a-zA-Z ]{1,60}$")) throw new InvalidInputException("Use letters and spaces only (1-60 characters).");
        if (username.equals(newName)) throw new InvalidInputException("Choose a different name.");
        for (String[] row : users) {
            if (!row[0].equals(username) && row[0].equalsIgnoreCase(newName)) throw new InvalidInputException("Username already exists!");
        }
        String[] account = users.stream().filter(row -> row[0].equals(username)).findFirst()
                .orElseThrow(() -> new InvalidInputException("Account not found."));
        boolean isAdmin = account == admin;
        String password = isAdmin ? adminPass : SecurityHandler.decrypt(account[3], adminPass, adminName);
        if (!SecurityHandler.verifyPassword(password, username, account[1])) throw new InvalidInputException("Account credentials are inconsistent.");
        if (isAdmin) {
            for (String[] row : users) {
                if (row[2].equals("TEACHER")) {
                    String teacherPass = SecurityHandler.decrypt(row[3], adminPass, adminName);
                    if (!SecurityHandler.verifyPassword(teacherPass, row[0], row[1])) throw new InvalidInputException("Teacher credentials are inconsistent.");
                    row[3] = SecurityHandler.encrypt(teacherPass, adminPass, newName);
                }
            }
        }
        List<String> students = isAdmin ? null : PasswordChangeHandler.rekeyRecords(DataHandler.STUDENTS_FILE, username, password, newName, password);
        List<String> logs = PasswordChangeHandler.rekeyRecords(ActivityLogHandler.LOGS_FILE, username, password, newName, password);
        account[0] = newName;
        account[1] = SecurityHandler.hashPassword(password, newName);
        String message = "Account renamed: " + username + " -> " + newName;
        ActivityLogHandler.addEntry(logs, isAdmin ? newName : adminName, adminPass, message);
        if (!isAdmin) ActivityLogHandler.addEntry(logs, newName, password, "Account renamed by administrator: " + username + " -> " + newName);
        PasswordChangeHandler.commit(users.stream().map(row -> String.join(",", row)).toList(), students, logs);
        if (isAdmin) UserSession.startSession(newName, adminPass, "ADMIN");
    }
}
