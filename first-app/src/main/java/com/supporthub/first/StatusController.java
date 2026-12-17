package com.supporthub.first;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Returns JSON instead of HTML: the return value is written to the response body. */
@RestController
public class StatusController {

    public record DeskStatus(boolean open, String hours) { }

    private final SupportDesk desk;

    public StatusController(SupportDesk desk) {
        this.desk = desk;
    }

    @GetMapping("/api/status")
    public DeskStatus status() {
        return new DeskStatus(desk.isOpenNow(), desk.openingHours());
    }
}
