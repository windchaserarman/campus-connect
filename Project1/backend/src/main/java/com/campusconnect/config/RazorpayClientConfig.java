package com.campusconnect.config;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RazorpayClientConfig {

    @Bean
    public RazorpayClient razorpayClient(RazorpayProperties properties) {
        try {
            String key = properties.getKey() != null ? properties.getKey() : "";
            String secret = properties.getSecret() != null ? properties.getSecret() : "";
            return new RazorpayClient(key, secret);
        } catch (RazorpayException e) {
            throw new IllegalStateException("Failed to initialize Razorpay client", e);
        }
    }
}
