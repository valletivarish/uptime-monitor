package com.varish.uptime.statuspage;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusPageController {

    private final StatusPageService statusPageService;

    public StatusPageController(StatusPageService statusPageService) {
        this.statusPageService = statusPageService;
    }

    @GetMapping("/api/public/status/{slug}")
    public StatusPage get(@PathVariable String slug) {
        return statusPageService.get(slug);
    }
}
