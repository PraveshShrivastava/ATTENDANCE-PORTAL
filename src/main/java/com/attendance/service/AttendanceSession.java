package com.attendance.service;

import com.attendance.model.Student;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

/**
 * A live roll-call, kept in memory until the teacher saves it.
 *
 *  - Queue  : students waiting to be called (FIFO, in roll-number order)
 *  - Stack  : every mark made, so Undo pops the latest one (LIFO)
 *  - HashMap: roll number -> "P" / "A" for students already marked
 *
 * Nothing touches the database until {@link AttendanceService#finalizeSession} is called,
 * so a teacher can undo freely or cancel the whole roll-call.
 */
public class AttendanceSession {

    /** One entry on the undo stack. */
    private static final class Action {
        final Student student;
        final String status;

        Action(Student student, String status) {
            this.student = student;
            this.status = status;
        }
    }

    private final String subjectCode;
    private final String date;
    private final int period;
    private final int classSize;

    // Deque used as a Queue (offer/poll) - addFirst() lets Undo put a student back at the front.
    private final Deque<Student> queue = new ArrayDeque<>();
    private final Stack<Action> undoStack = new Stack<>();
    private final Map<String, String> marks = new HashMap<>();
    private final Map<String, Student> byRoll = new LinkedHashMap<>();

    public AttendanceSession(String subjectCode, String date, int period, List<Student> students) {
        this.subjectCode = subjectCode;
        this.date = date;
        this.period = period;
        this.classSize = students.size();
        for (Student s : students) {
            queue.offer(s);
            byRoll.put(s.getRollNo(), s);
        }
    }

    public String getSubjectCode() { return subjectCode; }
    public String getDate() { return date; }
    public int getPeriod() { return period; }

    public synchronized Student peekNext() {
        return queue.peek();
    }

    public synchronized boolean isComplete() {
        return queue.isEmpty();
    }

    /** Marks the student at the front of the queue. */
    public synchronized void markNext(boolean present) {
        Student s = queue.poll();
        if (s == null) {
            return;
        }
        String status = present ? "P" : "A";
        marks.put(s.getRollNo(), status);
        undoStack.push(new Action(s, status));
    }

    /** Marks everybody still in the queue at once (e.g. "rest are present"). */
    public synchronized void markAllRemaining(boolean present) {
        while (!queue.isEmpty()) {
            markNext(present);
        }
    }

    /** Pops the last mark off the stack and puts that student back at the front of the queue. */
    public synchronized boolean undo() {
        if (undoStack.isEmpty()) {
            return false;
        }
        Action last = undoStack.pop();
        marks.remove(last.student.getRollNo());
        queue.addFirst(last.student);
        return true;
    }

    public synchronized Map<String, String> getMarks() {
        return new LinkedHashMap<>(marks);
    }

    public synchronized Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("active", true);
        m.put("subjectCode", subjectCode);
        m.put("date", date);
        m.put("period", period);
        m.put("classSize", classSize);
        m.put("markedCount", marks.size());
        m.put("present", marks.values().stream().filter("P"::equals).count());
        m.put("absent", marks.values().stream().filter("A"::equals).count());
        m.put("complete", queue.isEmpty());
        m.put("canUndo", !undoStack.isEmpty());
        Student next = queue.peek();
        m.put("next", next == null ? null : next.toMap());

        List<Object> waiting = new ArrayList<>();
        for (Student s : queue) {
            waiting.add(s.getRollNo());
        }
        m.put("queue", waiting);

        // Roll call in roll-number order with the mark (or null if not called yet)
        List<Object> roster = new ArrayList<>();
        for (Student s : byRoll.values()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("rollNo", s.getRollNo());
            r.put("name", s.getName());
            r.put("status", marks.get(s.getRollNo()));
            roster.add(r);
        }
        m.put("roster", roster);
        return m;
    }
}
