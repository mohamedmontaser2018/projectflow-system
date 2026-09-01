package com.projectflow.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Placeholder for outbound integration with external systems (e.g. Slack/Teams webhooks,
 * a calendar sync, an SSO directory push). Scoped deliberately small for this project —
 * logs the event rather than making a real outbound call, but gives the integration
 * package a real seam where that would plug in.
 */
@Component
public class ExternalWebhookNotifier {

    private static final Logger log = LoggerFactory.getLogger(ExternalWebhookNotifier.class);

    public void notifyCriticalPathChanged(Long projectId, int newProjectDurationDays) {
        log.info("[integration] project {} critical path recalculated, new duration = {} day(s)",
                projectId, newProjectDurationDays);
    }
}
