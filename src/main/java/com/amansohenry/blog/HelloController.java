package com.amansohenry.blog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/")
    public String home() {
        return "CBA Blogging App is running";
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }
}
