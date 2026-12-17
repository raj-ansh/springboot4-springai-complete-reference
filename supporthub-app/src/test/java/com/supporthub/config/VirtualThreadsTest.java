package com.supporthub.config;

import org.apache.tomcat.util.threads.VirtualThreadExecutor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.tomcat.TomcatWebServer;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.core.task.AsyncTaskExecutor;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

/** spring.threads.virtual.enabled=true, checked in the running application. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class VirtualThreadsTest {

    @Autowired
    WebServerApplicationContext context;

    @Autowired
    AsyncTaskExecutor applicationTaskExecutor;

    @Test
    void tomcatHandlesEachRequestOnAVirtualThread() {
        var tomcat = ((TomcatWebServer) context.getWebServer()).getTomcat();
        var executor = tomcat.getConnector().getProtocolHandler().getExecutor();
        assertThat(executor).isInstanceOf(VirtualThreadExecutor.class);
    }

    @Test
    void asyncTasksRunOnVirtualThreadsToo() throws Exception {
        CompletableFuture<Thread> thread =
                applicationTaskExecutor.submitCompletable(Thread::currentThread);
        assertThat(thread.get().isVirtual()).isTrue();
    }
}
