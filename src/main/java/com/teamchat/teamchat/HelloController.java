package com.teamchat.teamchat;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {
    @GetMapping("/hello")
    public String hello() {
        return "Habari Gabriel,Team Chat inafanya kazi!";
    }
}