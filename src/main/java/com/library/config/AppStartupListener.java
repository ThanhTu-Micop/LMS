package com.library.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

/**
 * Application startup and shutdown integration owned by Person 2.
 *
 * <p>Startup fails fast when the PostgreSQL JDBC driver is missing from the deployed WAR,
 * and logs which database settings came from the environment without ever printing the
 * password. It deliberately does not open a connection: a temporarily unavailable database
 * must not prevent Tomcat from deploying the application and showing the friendly 500 page.
 */
public class AppStartupListener implements ServletContextListener {

    private static final String JDBC_DRIVER = "org.postgresql.Driver";

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        try {
            Class.forName(JDBC_DRIVER);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                    "PostgreSQL JDBC driver is missing from the deployed application", e);
        }
        context.log("Library Management System started; PostgreSQL JDBC driver loaded.");
        logConfigurationSource(context, "DB_URL", "default jdbc:postgresql://127.0.0.1:5432/library_db");
        logConfigurationSource(context, "DB_USER", "default library_app");
        context.log("DB_PASSWORD is " + (isSet("DB_PASSWORD") || isSet("DB_CONFIG")
                ? "configured" : "not configured"));
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        deregisterApplicationDrivers(context);
        context.log("Library Management System stopped.");
    }

    private static void logConfigurationSource(ServletContext context, String name, String defaultValue) {
        context.log(name + " is " + (isSet(name) ? "set in the environment" : "not set; using " + defaultValue));
    }

    private static boolean isSet(String name) {
        String value = System.getenv(name);
        return value != null && !value.trim().isEmpty();
    }

    /**
     * Removes drivers loaded by this web application so Tomcat can reload it without a
     * JDBC driver memory leak.
     */
    private static void deregisterApplicationDrivers(ServletContext context) {
        ClassLoader applicationClassLoader = AppStartupListener.class.getClassLoader();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() != applicationClassLoader) {
                continue;
            }
            try {
                DriverManager.deregisterDriver(driver);
            } catch (SQLException e) {
                context.log("Could not deregister JDBC driver " + driver.getClass().getName(), e);
            }
        }
    }
}
