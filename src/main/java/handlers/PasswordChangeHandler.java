package handlers;

import exceptions.InvalidInputException;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PasswordChangeHandler {

    private static final Path DATA = Path.of("Data");
    private static final Path USERS = Path.of(DataHandler.USERS_FILE);
    private static final Path STUDENTS = Path.of(DataHandler.STUDENTS_FILE);
    private static final Path LOGS = Path.of(ActivityLogHandler.LOGS_FILE);
    private static final Path PENDING = DATA.resolve(".password-change-pending");

    //It verifies the current password and re-encrypts the data protected by that password.
    public static synchronized void changeOwnPassword(String current, String replacement,
                                                       String adminApproval) throws Exception {
        if (recoveryPending()) throw new IOException("Password change recovery required.");
        String username = UserSession.getUsername();
        String role = UserSession.getRole();
        if (username == null || !("ADMIN".equals(role) || "TEACHER".equals(role))) {
            throw new InvalidInputException("Please sign in again.");
        }
        List<String[]> users = DataHandler.loadUsers();
        validateUsers(users);
        String[] account = users.stream().filter(row -> row[0].equals(username) && row[2].equals(role))
                .findFirst().orElseThrow(() -> new InvalidInputException("Account not found."));
        if (!SecurityHandler.verifyPassword(current, username, account[1])) {
            throw new InvalidInputException("Current password is incorrect.");
        }
        validateReplacement(current, replacement);
        String[] admin = users.stream().filter(row -> row[2].equals("ADMIN")).findFirst()
                .orElseThrow(() -> new IOException("Missing administrator."));
        List<String> updatedStudents = null;

        if (role.equals("ADMIN")) {
            // The administrator password is also the key used to protect teacher passwords.
            for (String[] row : users) {
                if (!row[2].equals("TEACHER")) continue;
                String teacherPassword = SecurityHandler.decrypt(row[3], current, username);
                if (!SecurityHandler.verifyPassword(teacherPassword, row[0], row[1])) {
                    throw new IOException("Teacher credentials are inconsistent.");
                }
                row[3] = SecurityHandler.encrypt(teacherPassword, replacement, username);
            }
        } else {
            // Symmetric admin encryption requires the admin key to update the recoverable password.
            if (adminApproval == null || !SecurityHandler.verifyPassword(adminApproval, admin[0], admin[1])) {
                throw new InvalidInputException("Administrator approval password is incorrect.");
            }
            String storedPassword = SecurityHandler.decrypt(account[3], adminApproval, admin[0]);
            if (!storedPassword.equals(current)) throw new IOException("Teacher credentials are inconsistent.");
            updatedStudents = rekeyRecords(DataHandler.STUDENTS_FILE, username, current, username, replacement);
            account[3] = SecurityHandler.encrypt(replacement, adminApproval, admin[0]);
        }
        account[1] = SecurityHandler.hashPassword(replacement, username);
        List<String> updatedUsers = users.stream().map(row -> String.join(",", row)).toList();
        // Nothing on disk changes until all decryption, validation and encryption have succeeded.
        List<String> logs = rekeyRecords(ActivityLogHandler.LOGS_FILE, username, current, username, replacement);
        ActivityLogHandler.addEntry(logs, username, replacement, "Password changed");
        commit(updatedUsers, updatedStudents, logs);
        UserSession.cleanSession();
    }

    //It re-encrypts records whose key depends on an account name or password.
    static List<String> rekeyRecords(String file, String owner, String oldPassword,
                                     String newOwner, String newPassword) throws Exception {
        List<String> updated = new ArrayList<>();
        for (String line : DataHandler.readLines(file, true)) {
            if (line.isBlank()) { updated.add(line); continue; }
            String[] parts = line.trim().split(",", -1);
            if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
                throw new IOException("Malformed encrypted record.");
            }
            if (parts[1].equals(owner)) {
                String payload = SecurityHandler.decrypt(parts[0], oldPassword, owner);
                updated.add(SecurityHandler.encrypt(payload, newPassword, newOwner) + "," + newOwner);
            } else {
                updated.add(line);
            }
        }
        return updated;
    }

    //It checks the new password before any data is modified.
    private static void validateReplacement(String current, String replacement) throws InvalidInputException {
        if (replacement == null || replacement.length() < 6 || replacement.length() > 128
                || replacement.isBlank() || !replacement.equals(replacement.trim())
                || replacement.chars().anyMatch(Character::isISOControl)) {
            throw new InvalidInputException("Use 6-128 characters, without outer spaces.");
        }
        if (replacement.equals(current)) {
            throw new InvalidInputException("Choose a different new password.");
        }
    }

    //It checks that all accounts can be updated without losing malformed or duplicate records.
    static void validateUsers(List<String[]> users) throws IOException {
        Set<String> names = new HashSet<>();
        int admins = 0;
        for (String[] row : users) {
            if (row.length != 4 || row[0].isEmpty() || row[1].isEmpty() || row[3].isEmpty()
                    || !(row[2].equals("ADMIN") || row[2].equals("TEACHER")) || !names.add(row[0])) {
                throw new IOException("Malformed or duplicate user record.");
            }
            if (row[2].equals("ADMIN")) admins++;
        }
        if (admins != 1) throw new IOException("Expected exactly one administrator.");
    }

    //It checks if a password change needs to be recovered.
    public static boolean recoveryPending() {
        return Files.exists(PENDING);
    }

    //It finishes an interrupted password change before the application loads its data.
    public static synchronized void recoverPendingChange() throws IOException {
        if (!recoveryPending()) return;
        // Staged files remain available until all live files have been replaced.
        if (!Files.isRegularFile(PENDING.resolve("users.txt")) || !Files.isRegularFile(PENDING.resolve("students.txt"))) {
            throw new IOException("Incomplete password-change recovery files. Restore a consistent backup.");
        }
        if (Files.exists(PENDING.resolve("v3")) && !Files.isRegularFile(PENDING.resolve("activity.txt"))) {
            throw new IOException("Incomplete activity recovery file. Restore a consistent backup.");
        }
        replaceFromStage(PENDING.resolve("users.txt"), USERS);
        replaceFromStage(PENDING.resolve("students.txt"), STUDENTS);
        // Older V2 recovery folders did not contain a log file.
        if (Files.exists(PENDING.resolve("activity.txt"))) {
            replaceFromStage(PENDING.resolve("activity.txt"), LOGS);
        }
        // Atomically retire the complete transaction before removing its contents.
        Path retired = Files.createTempDirectory(DATA, ".password-change-done-");
        Files.delete(retired);
        Files.move(PENDING, retired, StandardCopyOption.ATOMIC_MOVE);
        cleanup(retired);
    }

    //It stages the data and activity files before replacing the active files.
    static synchronized void commit(List<String> users, List<String> students, List<String> logs) throws IOException {
        if (recoveryPending()) throw new IOException("Account/data recovery required. Restart the application.");
        Path stage = Files.createTempDirectory(DATA, ".password-change-stage-");
        try {
            if (users == null) Files.copy(USERS, stage.resolve("users.txt"));
            else DataHandler.writeLines(stage.resolve("users.txt").toString(), users, false);
            if (students == null) {
                Files.copy(STUDENTS, stage.resolve("students.txt"));
            } else {
                DataHandler.writeLines(stage.resolve("students.txt").toString(), students, false);
            }
            DataHandler.writeLines(stage.resolve("activity.txt").toString(), logs, false);
            Files.createFile(stage.resolve("v3"));
            Files.move(stage, PENDING, StandardCopyOption.ATOMIC_MOVE);
            recoverPendingChange();
        } finally {
            cleanup(stage); // never remove PENDING on failure
        }
    }

    //It atomically replaces one active data file with its staged copy.
    private static void replaceFromStage(Path source, Path target) throws IOException {
        Path temp = Files.createTempFile(DATA, ".password-change-", ".tmp");
        try {
            Files.copy(source, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
        }
    }

    //It removes temporary files without removing a pending recovery.
    private static void cleanup(Path dir) {
        try {
            Files.deleteIfExists(dir.resolve("users.txt"));
            Files.deleteIfExists(dir.resolve("students.txt"));
            Files.deleteIfExists(dir.resolve("activity.txt"));
            Files.deleteIfExists(dir.resolve("v3"));
            Files.deleteIfExists(dir);
        } catch (IOException ignored) { /* encrypted staging files remain inside ignored Data */ }
    }
}
