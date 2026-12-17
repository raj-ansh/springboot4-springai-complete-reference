package com.supporthub.container;

import com.supporthub.container.lifecycle.CannedReplyCatalog;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

class LifecycleTest {

    @Test
    void preDestroyRunsWhenTheContextCloses() {
        ConfigurableApplicationContext context =
                SpringApplication.run(ContainerExamplesApplication.class);
        CannedReplyCatalog catalog = context.getBean(CannedReplyCatalog.class);
        assertThat(catalog.isClosed()).isFalse();

        context.close();

        assertThat(catalog.isClosed()).isTrue();
    }
}
