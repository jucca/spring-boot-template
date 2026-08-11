package com.example.clients.http;

import java.util.Map;

import org.springframework.web.service.annotation.GetExchange;

public interface SampleApi {

    @GetExchange("/get")
    Map<String, Object> echo();
}
