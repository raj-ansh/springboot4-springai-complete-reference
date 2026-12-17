package com.supporthub.first;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

/** Tests only the web layer: the SupportDesk service is replaced by a Mockito mock. */
@WebMvcTest({HomeController.class, StatusController.class})
class HomeControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    SupportDesk desk;

    @Test
    void homePageShowsOpeningStatusAndTopics() {
        given(desk.isOpenNow()).willReturn(true);
        given(desk.openingHours()).willReturn("08:00–20:00");
        given(desk.popularTopics()).willReturn(List.of("Resetting your password"));

        assertThat(mvc.get().uri("/"))
                .hasStatusOk()
                .hasViewName("home")
                .bodyText()
                .contains("Our team is online now")
                .contains("Resetting your password");
    }

    @Test
    void statusEndpointReturnsJson() {
        given(desk.isOpenNow()).willReturn(false);
        given(desk.openingHours()).willReturn("08:00–20:00");

        assertThat(mvc.get().uri("/api/status"))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        { "open": false, "hours": "08:00–20:00" }
                        """);
    }
}
