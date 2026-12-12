import model.StudentModel;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

//It verifies that the student model can be used without JavaFX.
public class StudentModelRegression {
    private static int passed;

    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        System.out.println("PASS: " + name);
        passed++;
    }

    public static void main(String[] args) {
        StudentModel student = new StudentModel("1001", "Student One", 95, "Teacher One");
        check(student.getId().equals("1001") && student.getName().equals("Student One")
                && student.getGrade() == 95 && student.getTeacher().equals("Teacher One"), "Constructor and getters");
        student.setId("1002");
        student.setName("Student Two");
        student.setGrade(52);
        student.setTeacher("Teacher Two");
        check(student.getId().equals("1002") && student.getName().equals("Student Two")
                && student.getGrade() == 52 && student.getTeacher().equals("Teacher Two"), "Setters");
        Map<String, Class<?>> fields = Arrays.stream(StudentModel.class.getDeclaredFields())
                .collect(Collectors.toMap(field -> field.getName(), field -> field.getType()));
        check(fields.equals(Map.of("id", String.class, "name", String.class,
                "grade", int.class, "teacher", String.class)), "Only four plain data fields");
        check(Arrays.stream(StudentModel.class.getDeclaredMethods()).noneMatch(method ->
                method.getName().equals("getSelect") || method.getName().equals("setSelect")), "No selection API");
        System.out.println("Passed " + passed + " checks.");
    }
}
