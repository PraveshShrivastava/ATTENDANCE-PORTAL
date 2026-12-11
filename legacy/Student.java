public class Student {
    private String rollNo;
    private String name;
    private int totalClasses;
    private int attendedClasses;

    public Student(String rollNo, String name, int totalClasses, int attendedClasses) {
        this.rollNo = rollNo;
        this.name = name;
        this.totalClasses = totalClasses;
        this.attendedClasses = attendedClasses;
    }

    public void markPresent() {
        this.totalClasses++;
        this.attendedClasses++;
    }

    public void markAbsent() {
        this.totalClasses++;
    }

    // Used when popping from the Stack to undo the last action
    public void undoAttendance(boolean wasPresent) {
        if (this.totalClasses > 0) {
            this.totalClasses--;
            if (wasPresent && this.attendedClasses > 0) {
                this.attendedClasses--;
            }
        }
    }

    public double getPercentage() {
        if (totalClasses == 0) return 0.0;
        return ((double) attendedClasses / totalClasses) * 100.0;
    }

    public String getRollNo() { return rollNo; }
    public String getName() { return name; }
    public int getTotalClasses() { return totalClasses; }
    public int getAttendedClasses() { return attendedClasses; }

    @Override
    public String toString() {
        return String.format("%s - %s | %d/%d (%.1f%%)", 
            rollNo, name, attendedClasses, totalClasses, getPercentage());
    }
}
