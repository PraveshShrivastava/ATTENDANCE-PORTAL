import java.io.IOException;
import java.io.PrintWriter;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class AttendanceServlet extends HttpServlet {
    private AttendanceManager manager = new AttendanceManager();
    private String today = "2026-11-24";

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");

        if ("start".equals(action)) {
            manager.startSession();
        } else if ("present".equals(action)) {
            manager.markNextStudent(true, today);
        } else if ("absent".equals(action)) {
            manager.markNextStudent(false, today);
        } else if ("undo".equals(action)) {
            manager.undoLastAction();
        } else if ("save".equals(action)) {
            manager.saveReportAsync(today);
        }

        renderPage(resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        renderPage(resp);
    }

    private void renderPage(HttpServletResponse resp) throws IOException {
        resp.setContentType("text/html");
        PrintWriter out = resp.getWriter();
        Student next = manager.getNextStudent();

        out.println("<html><head><title>Live Attendance</title>");
        out.println("<style>");
        out.println("body { font-family: Arial, sans-serif; margin: 30px; background: #f9f9f9; }");
        out.println("table { border-collapse: collapse; width: 70%; margin-top: 20px; background: white; }");
        out.println("th, td { border: 1px solid #ccc; padding: 10px; text-align: left; }");
        out.println("th { background: #0066cc; color: white; }");
        out.println(".low { color: red; font-weight: bold; }");
        out.println("button { padding: 10px 16px; margin-right: 8px; cursor: pointer; border: none; border-radius: 4px; font-weight: bold; }");
        out.println("</style></head><body>");

        out.println("<h2>Live Attendance Session (" + today + ")</h2>");

        if (next != null) {
            out.println("<div style='padding:20px; border:1px solid #0066cc; background:#eef6ff; width:65%; border-radius:6px;'>");
            out.println("<h3>Next in Queue: " + next.getRollNo() + " - " + next.getName() + "</h3>");
            out.println("<form method='post' action='attendance'>");
            out.println("<button name='action' value='present' style='background:green; color:white;'>Present</button>");
            out.println("<button name='action' value='absent' style='background:crimson; color:white;'>Absent</button>");
            out.println("<button name='action' value='undo' style='background:#555; color:white;'>Undo Last (Stack Pop)</button>");
            out.println("</form></div>");
        } else {
            out.println("<div style='padding:15px; border:1px solid green; background:#eaffea; width:65%; border-radius:6px;'>");
            out.println("<p style='color:green; font-weight:bold;'>All students in the Queue have been processed!</p>");
            out.println("<form method='post' action='attendance'>");
            out.println("<button name='action' value='start' style='background:#0066cc; color:white;'>Restart Session</button>");
            out.println("<button name='action' value='undo' style='background:#555; color:white;'>Undo Last</button>");
            out.println("<button name='action' value='save' style='background:orange; color:black;'>Save Backup File (Thread)</button>");
            out.println("</form></div>");
        }

        out.println("<h3>Live Class Roster</h3>");
        out.println("<table><tr><th>Roll No</th><th>Name</th><th>Attended</th><th>Total</th><th>Percentage</th></tr>");
        for (Student s : manager.getAllStudents()) {
            String rowClass = (s.getPercentage() < 75.0) ? "class='low'" : "";
            out.println("<tr " + rowClass + "><td>" + s.getRollNo() + "</td><td>" + s.getName() + "</td><td>" + s.getAttendedClasses() + "</td><td>" + s.getTotalClasses() + "</td><td>" + String.format("%.1f%%", s.getPercentage()) + "</td></tr>");
        }
        out.println("</table>");

        out.println("<h3>Defaulters (&lt; 75% via Stream API)</h3><ul>");
        for (Student d : manager.getDefaulters()) {
            out.println("<li class='low'>" + d.getRollNo() + " - " + d.getName() + " (" + String.format("%.1f%%", d.getPercentage()) + ")</li>");
        }
        out.println("</ul></body></html>");
    }
}