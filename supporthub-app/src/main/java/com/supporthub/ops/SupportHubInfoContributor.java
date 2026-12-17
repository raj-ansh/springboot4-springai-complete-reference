package com.supporthub.ops;

import com.supporthub.config.SupportHubProperties;
import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Adds service-level targets to {@code /actuator/info} so operators can see
 * what "good" looks like without reading the configuration files.
 */
@Component
public class SupportHubInfoContributor implements InfoContributor {

    private final SupportHubProperties properties;

    public SupportHubInfoContributor(SupportHubProperties properties) {
        this.properties = properties;
    }

    @Override
    public void contribute(Info.Builder builder) {
        builder.withDetail("supporthub", Map.of(
                "urgentResponseTarget", properties.urgentResponseTarget().toString(),
                "backlogWarningThreshold", properties.backlogWarningThreshold()));
    }
}
