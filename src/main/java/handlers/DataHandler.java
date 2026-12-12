package handlers;

import model.StudentModel;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class DataHandler {

    static final String STUDENTS_FILE = "Data/students.txt";
    static final String USERS_FILE = "Data/users.txt";

    //It writes a list of lines to the specified file safely using try-with-resources.
    static void writeLines(String filePath, List<String> lines, boolean append) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, append))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    //It reads all non-empty lines from the specified file safely.
    private static List<String> readLines(String filePath) throws IOException {
        return readLines(filePath, false);
    }

    //It optionally preserves the original lines during password changes.
    static List<String> readLines(String filePath, boolean preserveLines) throws IOException {
        if (PasswordChangeHandler.recoveryPending()) throw new IOException("Data recovery required. Restart the application.");
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (preserveLines) {
                    lines.add(line);
                } else if (!line.trim().isEmpty()) {
                    lines.add(line.trim());
                }
            }
        }
        return lines;
    }

    /*
    It creates the Data folder and initializes users.txt and students.txt if they do not exist.
    Default ADMIN: Ahmed / admin123
    Default TEACHER: Mohamed / teacher123
     */
    public static void initializeFiles() throws Exception {
        new File("Data").mkdirs();
        PasswordChangeHandler.recoverPendingChange();

        File uFile = new File(USERS_FILE);
        if (!uFile.exists()) {
            List<String> defaultUsers = new ArrayList<>();

            String adminHash = SecurityHandler.hashPassword("admin123", "Ahmed");
            defaultUsers.add("Ahmed," + adminHash + ",ADMIN,NONE");

            String teacherHash = SecurityHandler.hashPassword("teacher123", "Mohamed");
            String encryptedTeacherPass = SecurityHandler.encrypt("teacher123", "admin123", "Ahmed");
            defaultUsers.add("Mohamed," + teacherHash + ",TEACHER," + encryptedTeacherPass);

            writeLines(USERS_FILE, defaultUsers, false);
        }

        File logFile = new File(ActivityLogHandler.LOGS_FILE);
        if (!logFile.exists()) logFile.createNewFile();

        File sFile = new File(STUDENTS_FILE);
        if (!sFile.exists()) {
            sFile.createNewFile();
        }
    }

    //It loads all user records from the users file as string arrays.
    public static List<String[]> loadUsers() throws IOException {
        List<String[]> users = new ArrayList<>();
        List<String> lines = readLines(USERS_FILE);

        for (String line : lines) {
            users.add(line.split(",", -1));
        }
        return users;
    }

    //It hashes and encrypts a new teacher's credentials and appends them to the users file.
    public static void saveTeacher(String username, String teacherPass, String adminPass, String adminName) throws Exception {
        for (String[] user : loadUsers()) {
            if (user[0].equals(username)) {
                throw new exceptions.InvalidInputException("Username already exists!");
            }
        }
        String teacherHash = SecurityHandler.hashPassword(teacherPass, username);
        String encryptedPass = SecurityHandler.encrypt(teacherPass, adminPass, adminName);
        String line = username + "," + teacherHash + ",TEACHER," + encryptedPass;
        List<String> users = readLines(USERS_FILE);
        users.add(line);
        PasswordChangeHandler.commit(users, null, ActivityLogHandler.withSessionEntry("Teacher created: " + username));
    }

    //It filters and decrypts only the students assigned to a specific teacher.
    public static List<StudentModel> getStudentsByTeacher(String teacherName, String teacherPass) throws Exception {
        List<StudentModel> teacherStudents = new ArrayList<>();
        List<String> lines = readLines(STUDENTS_FILE);

        for (String line : lines) {
            String[] parts = line.split(",");
            if (parts.length == 2 && parts[1].equals(teacherName)) {
                String decryptedPayload = SecurityHandler.decrypt(parts[0], teacherPass, teacherName);
                String[] data = decryptedPayload.split(",");
                teacherStudents.add(new StudentModel(data[0], data[1], Integer.parseInt(data[2]), teacherName));
            }
        }
        return teacherStudents;
    }

    //It encrypts a single newly registered student's record and appends it to the students file.
    public static void saveStudent(StudentModel s, String teacherPass) throws Exception {
        String rawPayload = s.getId() + "," + s.getName() + "," + s.getGrade();
        String encryptedPayload = SecurityHandler.encrypt(rawPayload, teacherPass, s.getTeacher());
        String line = encryptedPayload + "," + s.getTeacher();
        List<String> students = readLines(STUDENTS_FILE);
        students.add(line);
        PasswordChangeHandler.commit(null, students, ActivityLogHandler.withSessionEntry("Student added: " + s.getId() + " - " + s.getName()));
    }

    //It updates only the specified teacher's encrypted student records without modifying other teachers' data.
    public static void updateTeacherStudents(String teacherName, String teacherPass, List<StudentModel> updatedList) throws Exception {
        List<String> allLines = readLines(STUDENTS_FILE);
        List<String> finalLines = new ArrayList<>();

        for (String line : allLines) {
            String[] parts = line.split(",");
            if (parts.length == 2 && !parts[1].equals(teacherName)) {
                finalLines.add(line);
            }
        }

        for (StudentModel s : updatedList) {
            String rawPayload = s.getId() + "," + s.getName() + "," + s.getGrade();
            String encryptedPayload = SecurityHandler.encrypt(rawPayload, teacherPass, teacherName);
            finalLines.add(encryptedPayload + "," + teacherName);
        }

        List<String> logs = ActivityLogHandler.withSessionEntry(null);
        if (teacherName.equals(UserSession.getUsername())) {
            List<StudentModel> oldStudents = getStudentsByTeacher(teacherName, teacherPass);
            for (StudentModel old : oldStudents) {
                StudentModel replacement = updatedList.stream().filter(s -> s.getId().equals(old.getId())).findFirst().orElse(null);
                if (replacement == null) {
                    ActivityLogHandler.addEntry(logs, teacherName, teacherPass, "Student deleted: " + old.getId() + " - " + old.getName());
                } else if (old.getGrade() != replacement.getGrade()) {
                    ActivityLogHandler.addEntry(logs, teacherName, teacherPass, "Grade updated: " + old.getId() + " - " + old.getGrade() + " -> " + replacement.getGrade());
                }
            }
        }
        PasswordChangeHandler.commit(null, finalLines, logs);
    }

    //It deletes a teacher from the users file and removes all their assigned students from the students file.
    public static void deleteTeacherAndStudents(String teacherUsername) throws Exception {
        List<String> userLines = readLines(USERS_FILE);
        List<String> updatedUsers = new ArrayList<>();

        for (String line : userLines) {
            String[] parts = line.split(",");
            if (!(parts[0].equals(teacherUsername) && parts[2].equals("TEACHER"))) {
                updatedUsers.add(line);
            }
        }


        List<String> studentLines = readLines(STUDENTS_FILE);
        List<String> updatedStudents = new ArrayList<>();

        for (String line : studentLines) {
            String[] parts = line.split(",");
            if (parts.length == 2 && !parts[1].equals(teacherUsername)) {
                updatedStudents.add(line);
            }
        }
        List<String> logs = ActivityLogHandler.withSessionEntry("Teacher deleted: " + teacherUsername);
        logs.removeIf(line -> line.trim().endsWith("," + teacherUsername));
        PasswordChangeHandler.commit(updatedUsers, updatedStudents, logs);
    }
}