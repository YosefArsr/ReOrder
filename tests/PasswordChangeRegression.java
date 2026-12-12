import handlers.PasswordChangeHandler;
import handlers.DataHandler;
import model.StudentModel;
import handlers.SecurityHandler;
import handlers.UserSession;
import exceptions.InvalidInputException;
import java.nio.file.*;
import java.util.*;

public class PasswordChangeRegression {
    private static final Path DATA = Path.of("Data");
    private static final Path USERS = DATA.resolve("users.txt"), STUDENTS = DATA.resolve("students.txt");
    private static final String A = "admin123", T = "teacher123", O = "otherTeacher123";
    private static final String NEW_T = "newTeacher#123", NEW_A = "newAdmin#12345";
    private static int passed;
    private static void check(boolean result, String name) {
        if (!result) throw new AssertionError(name);
        System.out.println("PASS: " + name); passed++;
    }
    private static String[] row(String user) throws Exception {
        return Files.readAllLines(USERS).stream().map(s -> s.split(",", -1)).filter(r -> r[0].equals(user)).findFirst().orElseThrow();
    }
    private static String student(String user) throws Exception {
        return Files.readAllLines(STUDENTS).stream().filter(s -> s.endsWith(","+user)).findFirst().orElseThrow();
    }
    private static String plainStudent(String user, String password) throws Exception {
        return SecurityHandler.decrypt(student(user).split(",")[0], password, user);
    }
    @FunctionalInterface interface Task { void run() throws Exception; }
    private static void rejected(Task task, String name) throws Exception {
        byte[] u = Files.readAllBytes(USERS), s = Files.readAllBytes(STUDENTS);
        try { task.run(); throw new AssertionError("Expected failure: " + name); }
        catch (InvalidInputException expected) { }
        check(Arrays.equals(u, Files.readAllBytes(USERS)) && Arrays.equals(s, Files.readAllBytes(STUDENTS)), name);
    }
    public static void main(String[] args) throws Exception {
        // Run in an empty disposable directory only; never overwrite real records.
        if (Files.exists(DATA)) throw new IllegalStateException("Run in an empty test directory.");
        DataHandler.initializeFiles();
        DataHandler.saveTeacher("Other", O, A, "Ahmed");
        DataHandler.saveStudent(new StudentModel("1", "Student One", 85, "Mohamed"), T);
        DataHandler.saveStudent(new StudentModel("2", "Student Two", 72, "Other"), O);
        // Existing readers trim outer whitespace; rotation must also recognize these records.
        List<String> initial = Files.readAllLines(STUDENTS);
        initial.set(0, "  " + initial.get(0) + "  ");
        Files.write(STUDENTS, initial);
        String otherStudent = student("Other"), oldOtherUser = String.join(",",row("Other"));
        rejected(() -> PasswordChangeHandler.changeOwnPassword(T, NEW_T, A), "Unauthenticated change rejected without writes");
        UserSession.startSession("Mohamed",T,"TEACHER");
        rejected(() -> PasswordChangeHandler.changeOwnPassword("wrong",NEW_T,A), "Wrong current password rejected without writes");
        rejected(() -> PasswordChangeHandler.changeOwnPassword(T,NEW_T,"wrong"), "Wrong approval rejected without writes");
        rejected(() -> PasswordChangeHandler.changeOwnPassword(T,"tiny",A), "Short password rejected without writes");
        rejected(() -> PasswordChangeHandler.changeOwnPassword(T," leadingSpace123",A), "Outer spaces rejected without writes");
        PasswordChangeHandler.changeOwnPassword(T,NEW_T,A);
        check(UserSession.getUsername()==null, "Teacher signed out");
        check(SecurityHandler.verifyPassword(NEW_T,"Mohamed",row("Mohamed")[1]),"New teacher password authenticates");
        check(!SecurityHandler.verifyPassword(T,"Mohamed",row("Mohamed")[1]),"Old teacher password rejected");
        check(plainStudent("Mohamed",NEW_T).equals("1,Student One,85"),"Teacher student data preserved");
        check(SecurityHandler.decrypt(row("Mohamed")[3],A,"Ahmed").equals(NEW_T),"Administrator can recover new teacher password");
        check(otherStudent.equals(student("Other")) && oldOtherUser.equals(String.join(",",row("Other"))),"Other teacher records untouched");
        List<StudentModel> actualStudents = DataHandler.getStudentsByTeacher("Mohamed", NEW_T);
        check(actualStudents.size() == 1 && actualStudents.get(0).getGrade() == 85,
                "Existing DataHandler reads the re-encrypted student");
        // A manager password change must preserve even a file without a final newline.
        Files.writeString(STUDENTS, String.join("\n", Files.readAllLines(STUDENTS)));
        byte[] studentsBefore = Files.readAllBytes(STUDENTS);
        UserSession.startSession("Ahmed",A,"ADMIN");
        PasswordChangeHandler.changeOwnPassword(A,NEW_A,null);
        check(UserSession.getUsername()==null,"Administrator signed out");
        check(SecurityHandler.verifyPassword(NEW_A,"Ahmed",row("Ahmed")[1]),"New administrator password authenticates");
        check(!SecurityHandler.verifyPassword(A,"Ahmed",row("Ahmed")[1]),"Old administrator password rejected");
        check(SecurityHandler.decrypt(row("Mohamed")[3],NEW_A,"Ahmed").equals(NEW_T),"Teacher credential re-encrypted for new admin key");
        check(SecurityHandler.decrypt(row("Other")[3],NEW_A,"Ahmed").equals(O),"All teacher credentials remain decryptable");
        check(Arrays.equals(studentsBefore,Files.readAllBytes(STUDENTS)),"Admin change leaves student ciphertext unchanged");
        UserSession.startSession("Mohamed",NEW_T,"TEACHER");
        rejected(() -> PasswordChangeHandler.changeOwnPassword(NEW_T,"anotherPass123",A),"Old admin approval no longer works");
        rejected(() -> PasswordChangeHandler.changeOwnPassword(NEW_T,NEW_T,NEW_A),"Unchanged password rejected");
        // A damaged ciphertext must prevent *all* changes before the commit starts.
        List<String> original = Files.readAllLines(STUDENTS);
        Files.write(STUDENTS,List.of("invalid,Mohamed",otherStudent));
        byte[] usersBefore = Files.readAllBytes(USERS), corrupt = Files.readAllBytes(STUDENTS);
        try { PasswordChangeHandler.changeOwnPassword(NEW_T,"anotherPass123",NEW_A); throw new AssertionError("Expected ciphertext failure"); }
        catch (Exception expected) { }
        check(Arrays.equals(usersBefore,Files.readAllBytes(USERS)) && Arrays.equals(corrupt,Files.readAllBytes(STUDENTS)),"Corrupt ciphertext aborts before writes");
        Files.write(STUDENTS,original);
        // Simulate interruption after the first file replacement; recovery replays both files.
        Path pending = Files.createDirectory(DATA.resolve(".password-change-pending"));
        Files.copy(USERS,pending.resolve("users.txt"));
        Files.copy(STUDENTS,pending.resolve("students.txt"));
        Files.writeString(STUDENTS,"interrupted");
        DataHandler.initializeFiles();
        check(!PasswordChangeHandler.recoveryPending() && plainStudent("Mohamed",NEW_T).equals("1,Student One,85"),"Interrupted change recovery restores both staged files");
        System.out.println("Passed " + passed + " checks.");
    }
}
