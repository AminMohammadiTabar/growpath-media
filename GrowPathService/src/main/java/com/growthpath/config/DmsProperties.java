package com.growthpath.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/** Connection and exact ownership scope for publication and public media delivery. */
@ConfigurationProperties("growthpath.dms")
public record DmsProperties(String baseUrl, String username, String password, String subsystem,
                       String ownerType, String ownerReference) {

    public boolean configured() {
        return StringUtils.hasText(baseUrl) && StringUtils.hasText(username) && StringUtils.hasText(password)
                && StringUtils.hasText(subsystem) && StringUtils.hasText(ownerType)
                && StringUtils.hasText(ownerReference);
    }

    @Override
    public String toString() {
        return "DmsProperties";
    }
}
