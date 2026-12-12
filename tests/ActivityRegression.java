import handlers.*;
import exceptions.InvalidInputException;
import model.StudentModel;
import java.nio.file.*;
import java.util.*;

public class ActivityRegression {
    private static final Path DATA = Path.of("Data");
    private static final Path LOGS = DATA.resolve("activity.txt");
    private static int passed;
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        System.out.println("PASS: " + name); passed++;
    }
    @FunctionalInterface interface Task { void run() throws Exception; }
    private static void reject(Task task, String name) throws Exception {
        byte[] before = Files.readAllBytes(LOGS);
        try { task.run(); throw new AssertionError("Expected rejection"); }
        catch (InvalidInputException expected) { }
        check(Arrays.equals(before, Files.readAllBytes(LOGS)), name);
    }
    private static boolean has(String owner, String text) throws Exception {
        return ActivityLogHandler.getActivity(owner).stream().anyMatch(s -> s.contains(text));
    }
    private static String[] row(String user) throws Exception {
        return DataHandler.loadUsers().stream().filter(r -> r[0].equals(user)).findFirst().orElseThrow();
    }
    public static void main(String[] args) throws Exception {
        if (Files.exists(DATA)) throw new IllegalStateException("Use a disposable directory.");
        DataHandler.initializeFiles();
        UserSession.startSession("Ahmed", "admin123", "ADMIN");
        ActivityLogHandler.record("Signed in");
        DataHandler.saveTeacher("Other", "otherpass", "admin123", "Ahmed");
        check(has("Ahmed", "Teacher created: Other"), "Admin creation activity");
        UserSession.startSession("Mohamed", "teacher123", "TEACHER");
        ActivityLogHandler.record("Signed in");
        DataHandler.saveStudent(new StudentModel("1", "Student One", 0, "Mohamed"), "teacher123");
        DataHandler.saveStudent(new StudentModel("2", "Student Two", 0, "Mohamed"), "teacher123");
        List<StudentModel> students = DataHandler.getStudentsByTeacher("Mohamed", "teacher123");
        students.get(0).setGrade(95); students.remove(1);
        DataHandler.updateTeacherStudents("Mohamed", "teacher123", students);
        check(has("Mohamed", "Signed in"), "Teacher login activity");
        check(has("Mohamed", "Student added: 1"), "Student addition activity");
        check(has("Mohamed", "Grade updated: 1 - 0 -> 95"), "Grade activity");
        check(has("Mohamed", "Student deleted: 2"), "Deletion activity");
        check(!Files.readString(LOGS).contains("Student One") && !Files.readString(LOGS).contains("Signed in"), "No plaintext activity payload");
        String cipher = Files.readAllLines(LOGS).stream().filter(s -> s.endsWith(",Mohamed")).findFirst().orElseThrow().split(",")[0];
        try { SecurityHandler.decrypt(cipher, "wrong", "Mohamed"); throw new AssertionError("Wrong key accepted"); }
        catch (javax.crypto.AEADBadTagException expected) { check(true, "Wrong password cannot decrypt activity"); }
        reject(() -> ActivityLogHandler.getActivity("Ahmed"), "Teacher cannot read admin activity");
        reject(() -> ActivityLogHandler.getActivity("Other"), "Teacher cannot read another teacher activity");
        reject(() -> AccountNameHandler.renameAccount("Mohamed", "New Teacher"), "Teacher cannot rename own account");
        PasswordChangeHandler.changeOwnPassword("teacher123", "abcdef", "admin123");
        UserSession.startSession("Mohamed", "abcdef", "TEACHER");
        check(has("Mohamed", "Grade updated") && has("Mohamed", "Password changed"), "Six-character password and activity rotation");
        UserSession.startSession("Ahmed", "admin123", "ADMIN");
        check(has("Mohamed", "Grade updated"), "Admin reads teacher activity");
        reject(() -> AccountNameHandler.renameAccount("Mohamed", "Other"), "Duplicate name rejected");
        AccountNameHandler.renameAccount("Mohamed", "New Teacher");
        check(SecurityHandler.verifyPassword("abcdef", "New Teacher", row("New Teacher")[1]), "Renamed teacher authenticates");
        check(DataHandler.getStudentsByTeacher("New Teacher", "abcdef").get(0).getGrade() == 95, "Rename preserves grade");
        check(has("New Teacher", "Grade updated") && has("New Teacher", "Account renamed"), "Teacher rename preserves history");
        AccountNameHandler.renameAccount("Ahmed", "New Admin");
        check(UserSession.getUsername().equals("New Admin") && SecurityHandler.verifyPassword("admin123", "New Admin", row("New Admin")[1]), "Admin rename updates session and authentication");
        check(has("New Admin", "Teacher created") && has("New Teacher", "Signed in"), "Admin rename preserves own and teacher history");
        PasswordChangeHandler.changeOwnPassword("admin123", "newadmin", null);
        UserSession.startSession("New Admin", "newadmin", "ADMIN");
        check(has("New Admin", "Password changed") && has("New Teacher", "Grade updated"), "Admin password change preserves both logs");
        Path pending = Files.createDirectory(DATA.resolve(".password-change-pending"));
        for (String file : List.of("users.txt", "students.txt", "activity.txt")) Files.copy(DATA.resolve(file), pending.resolve(file));
        Files.writeString(LOGS, "interrupted");
        DataHandler.initializeFiles();
        check(has("New Teacher", "Grade updated") && !PasswordChangeHandler.recoveryPending(), "Three-file recovery restores history");
        DataHandler.deleteTeacherAndStudents("Other");
        check(has("New Admin", "Teacher deleted: Other"), "Admin deletion logged");
        System.out.println("Passed " + passed + " checks.");
    }
}
