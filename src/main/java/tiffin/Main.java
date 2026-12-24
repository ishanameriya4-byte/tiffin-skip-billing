package tiffin;

import java.io.File;
import org.apache.catalina.Context;
import org.apache.catalina.loader.WebappLoader;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

/** Starts the app in an embedded Tomcat server. */
public class Main {
    public static void main(String[] args) throws Exception {
        Tomcat tomcat = start(8080);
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
        return tomcat;
    }
}
