package tiffin;

import java.io.File;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.loader.WebappLoader;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

/** Starts the app in an embedded Tomcat server. */
public class Main {
    public static void main(String[] args) throws Exception {
        Tomcat tomcat;
        try {
            tomcat = start(8080);
        } catch (IllegalStateException error) {
            System.err.println(error.getMessage());
            System.exit(1);
            return;
        }
        System.out.println("Open http://localhost:8080");
        tomcat.getServer().await();
    }

    public static Tomcat start(int port) throws Exception {
        Database.createTables();
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(new File("target/tomcat").getAbsolutePath());
        tomcat.setPort(port);
        tomcat.getConnector().setProperty("address", "127.0.0.1"); // this computer only

        Context app = tomcat.addWebapp("", new File("src/main/webapp").getAbsolutePath());
        app.setParentClassLoader(Main.class.getClassLoader());
        WebappLoader loader = new WebappLoader();
        loader.setDelegate(true); // use one copy of each class
        app.setLoader(loader);
        // Lets Tomcat find the @WebServlet and @WebFilter classes
        StandardRoot resources = new StandardRoot(app);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes",
                new File("target/classes").getAbsolutePath(), "/"));
        app.setResources(resources);
        tomcat.start();
        // Tomcat only logs this problem, and would keep running without being reachable
        if (tomcat.getConnector().getState() != LifecycleState.STARTED) {
            tomcat.stop();
            tomcat.destroy();
            throw new IllegalStateException("Port " + port + " is busy. The app may already be running: "
                    + "try http://localhost:" + port + ", or stop the other copy first.");
        }
        return tomcat;
    }
}
