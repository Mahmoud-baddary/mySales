package com.baddary.mysales.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;


import com.baddary.mysales.dto.OrderDTO;
import com.baddary.mysales.dto.OrderSearchDTO;
import com.baddary.mysales.dto.PageResponse;
import com.baddary.mysales.helper.Helper;
import com.baddary.mysales.util.TokenStore;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import javafx.concurrent.Task;

public class OrderApiService {
    private static final String BASE_URL = "http://localhost:8080/orders";
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OrderApiService() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    private HttpRequest.Builder addAuthHeader(HttpRequest.Builder builder) {
        String token = TokenStore.getToken();
        if (token != null && !token.isEmpty()) {
            return builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    public Task<OrderDTO> addOrderAsync(OrderDTO order) {
        return new Task<>() {
            @Override
            protected OrderDTO call() throws Exception {
                String json = objectMapper.writeValueAsString(order);
                HttpRequest request = addAuthHeader(HttpRequest.newBuilder())
                        .uri(URI.create(BASE_URL))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 201) {
                    return objectMapper.readValue(response.body(), OrderDTO.class);
                }
                throw Helper.getRelatedException(response);
            }
        };
    }

    public Task<PageResponse<OrderDTO>> searchOrdersAsync(OrderSearchDTO dto, int page, int size) {
        return new Task<>() {
            @Override
            protected PageResponse<OrderDTO> call() throws Exception {
                // Build URL with optional parameters
                String url = BASE_URL + "/search" + "?page=" + page + "&size=" + size;
                String json = objectMapper.writeValueAsString(dto);

                HttpRequest request = addAuthHeader(HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json)))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                   return objectMapper.readValue(response.body(), new TypeReference<PageResponse<OrderDTO>>() {});   
                }
                throw Helper.getRelatedException(response);

            }
        };
    }

    public Task<OrderDTO> findByIdAsync(Long id) {
        return new Task<>() {
            @Override
            protected OrderDTO call() throws Exception {
                String url = BASE_URL + "/" + id;
                HttpRequest request = addAuthHeader(HttpRequest.newBuilder())
                        .uri(URI.create(url))
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    return objectMapper.readValue(response.body(), OrderDTO.class);
                }
                throw Helper.getRelatedException(response);
            }
        };
    }
}
