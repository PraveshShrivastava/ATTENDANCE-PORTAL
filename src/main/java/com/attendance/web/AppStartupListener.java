package com.attendance.web;

import com.attendance.dao.DatabaseInitializer;
import com.attendance.service.NotificationService;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;

/** Creates / checks the database when the web app starts. */
public class AppStartupListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            DatabaseInitializer.init();
            sce.getServletContext().log("Attendance portal: database ready");
        } catch (Exception e) {
            throw new IllegalStateException("Could not initialise the database: " + e.getMessage(), e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        NotificationService.shutdown();
    }
}
