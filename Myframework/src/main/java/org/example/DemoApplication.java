package org.example;

import com.myframework.core.ApplicationContext;
import com.myframework.web.DispatcherServlet;
import com.myframework.web.MyHttpServer;

public class DemoApplication {
    public static void main(String[] args) {
        ApplicationContext ctx = new ApplicationContext("com.myframework", "org.example");

        // ★ ВОТ ЭТА СТРОКА НУЖНА ★
        DispatcherServlet dispatcher = ctx.getBean(DispatcherServlet.class);
        dispatcher.initMappings(ctx);

        MyHttpServer server = ctx.getBean(MyHttpServer.class);
        server.start(8080);
        System.out.println("\n✅ Сервер запущен! http://localhost:8080");
    }
}