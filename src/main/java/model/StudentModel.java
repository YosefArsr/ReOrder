package model;

public class StudentModel {

    private String id;
    private String name;
    private int grade;
    private String teacher;

    //It creates a new StudentModel object with the given details.
    public StudentModel(String id, String name, int grade, String teacher) {
        this.id = id;
        this.name = name;
        this.grade = grade;
        this.teacher = teacher;
    }

    //It returns the student's ID.
    public String getId() {
        return id;
    }

    //It sets the student's ID.
    public void setId(String id) {
        this.id = id;
    }

    //It returns the student's name.
    public String getName() {
        return name;
    }

    //It sets the student's name.
    public void setName(String name) {
        this.name = name;
    }

    //It returns the student's grade.
    public int getGrade() {
        return grade;
    }

    //It sets the student's grade.
    public void setGrade(int grade) {
        this.grade = grade;
    }

    //It returns the assigned teacher's username.
    public String getTeacher() {
        return teacher;
    }

    //It sets the assigned teacher's username.
    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }
}
