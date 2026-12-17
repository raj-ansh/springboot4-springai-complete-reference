package com.supporthub.first;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

/** Starts the whole application context, with real beans, and calls it through MockMvc. */
@SpringBootTest
@AutoConfigureMockMvc
class FirstAppApplicationTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void applicationStartsAndServesTheHomePage() {
        assertThat(mvc.get().uri("/"))
                .hasStatusOk()
                .bodyText().contains("Welcome to SupportHub");
    }
}
