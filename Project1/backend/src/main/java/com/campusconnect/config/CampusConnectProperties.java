package com.campusconnect.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "campusconnect")
public class CampusConnectProperties {

    /**
     * When true, forgot-password responses include a plaintext reset token for local testing (never in production).
     */
    private boolean exposeResetTokenForDev;

    public boolean isExposeResetTokenForDev() {
        return exposeResetTokenForDev;
    }

    public void setExposeResetTokenForDev(boolean exposeResetTokenForDev) {
        this.exposeResetTokenForDev = exposeResetTokenForDev;
    }
}
