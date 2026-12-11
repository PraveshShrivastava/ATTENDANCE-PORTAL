import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class AttendanceManager {
    
    private List<Student> studentList = new ArrayList<>();

   
    private Queue<Student> attendanceQueue = new LinkedList<>();

    
    private Stack<AttendanceAction> undoStack = new Stack<>();

   
    private Map<String, List<String>> dailyRecords = new HashMap<>();

   
    public static class AttendanceAction {
        Student student;
        boolean wasPresent;
        String date;

        public AttendanceAction(Student student, boolean wasPresent, String date) {
            this.student = student;
            this.wasPresent = wasPresent;
            this.date = date;
        }
    }

    public AttendanceManager() {
        
        studentList.add(new Student("CS01", "Aarav Sharma", 10, 9));
        studentList.add(new Student("CS02", "Diya Patel", 10, 6));  
        studentList.add(new Student("CS03", "Rohan Verma", 10, 8));
        studentList.add(new Student("CS04", "Sneha Kulkarni", 10, 5)); 
        studentList.add(new Student("CS05", "Vikram Joshi", 10, 10));

       
        studentList.sort((s1, s2) -> s1.getRollNo().compareTo(s2.getRollNo()));
    }

    
    public void startSession() {
        attendanceQueue.clear();
        undoStack.clear();
        attendanceQueue.addAll(studentList);
    }

    
    public Student getNextStudent() {
        return attendanceQueue.peek();
    }

    
    public void markNextStudent(boolean isPresent, String date) {
        Student current = attendanceQueue.poll(); 
        if (current == null) return;

        if (isPresent) {
            current.markPresent();
            dailyRecords.computeIfAbsent(date, k -> new ArrayList<>()).add(current.getRollNo());
        } else {
            current.markAbsent();
        }

       
        undoStack.push(new AttendanceAction(current, isPresent, date));
    }

   
    public boolean undoLastAction() {
        if (undoStack.isEmpty()) return false;

        AttendanceAction last = undoStack.pop();
        last.student.undoAttendance(last.wasPresent);

        if (last.wasPresent && dailyRecords.containsKey(last.date)) {
            dailyRecords.get(last.date).remove(last.student.getRollNo());
        }

        
        LinkedList<Student> tempQueue = (LinkedList<Student>) attendanceQueue;
        tempQueue.addFirst(last.student);
        return true;
    }

    
    public List<Student> getDefaulters() {
        return studentList.stream()
                .filter(s -> s.getPercentage() < 75.0)
                .collect(Collectors.toList());
    }

    public List<Student> getAllStudents() {
        return studentList;
    }

    
    public void saveReportAsync(String date) {
        Thread backupThread = new Thread(() -> {
            try (FileWriter writer = new FileWriter("Attendance_Report_" + date + ".txt")) {
                writer.write("=== Attendance Report (" + date + ") ===\n");
                for (Student s : studentList) {
                    writer.write(s.toString() + "\n");
                }
                System.out.println("\n[Background Thread] Report saved successfully!");
            } catch (IOException e) {
                System.out.println("Error saving report: " + e.getMessage());
            }
        });
        backupThread.start();
    }

    // Quick test runner so you can verify everything works right now
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        AttendanceManager manager = new AttendanceManager();
        String today = "2026-11-24";

        manager.startSession();
        System.out.println("=== Teacher Attendance Session (" + today + ") ===");

        while (manager.getNextStudent() != null) {
            Student s = manager.getNextStudent();
            System.out.print("\nNext in Queue -> " + s.getRollNo() + " (" + s.getName() + ") [P = Present, A = Absent, U = Undo]: ");
            String choice = sc.nextLine().trim().toUpperCase();

            if (choice.equals("P")) {
                manager.markNextStudent(true, today);
            } else if (choice.equals("A")) {
                manager.markNextStudent(false, today);
            } else if (choice.equals("U")) {
                if (manager.undoLastAction()) {
                    System.out.println("Undid last entry! Student returned to front of Queue.");
                } else {
                    System.out.println("Nothing in Stack to undo.");
                }
            }
        }

        System.out.println("\n--- Updated Class Roster ---");
        manager.getAllStudents().forEach(System.out::println);

        System.out.println("\n--- Defaulters (< 75% via Stream API) ---");
        manager.getDefaulters().forEach(System.out::println);

        manager.saveReportAsync(today);
        sc.close();
    }
}