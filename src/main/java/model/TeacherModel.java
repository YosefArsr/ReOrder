package model;

public class TeacherModel {

    private String username;
    private String password;
    private int studentCount;
    private String performance;

    //It constructs a TeacherModel object for the Admin Dashboard to display metrics.
    public TeacherModel(String username, String password, int studentCount, String performance) {
        this.username = username;
        this.password = password;
        this.studentCount = studentCount;
        this.performance = performance;
    }

    //It returns the teacher's username.
    public String getUsername() {
        return username;
    }

    //It returns the teacher's decrypted password for the admin view.
    public String getPassword() {
        return password;
    }

    //It returns the total number of students assigned to the teacher.
    public int getStudentCount() {
        return studentCount;
    }

    //It returns the formatted passing rate string.
    public String getPerformance() {
        return performance;
    }
}