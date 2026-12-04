package com.aivle.bookapp.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @GetMapping("/hello/{name}")
    public String hello(@PathVariable String name) {
        return "Hello " + name + "!";
    }

    @GetMapping("/hi")
    public String hi() {
        return "안녕하세요, 임한울입니다.";
    }

    @GetMapping("/greet")
    public String greet(@RequestParam String lang) {
        if (lang.equals("ko")) {
            return "안녕하세요.";
        }
        return "Hello";
    }
}
