package org.sms.slacknotification.service;

import org.sms.slacknotification.entity.SlackConnection;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.sms.slacknotification.repo.SlackConnectionRepository;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.BodyInserters;

@Service
public class SlackOAuthService {

    private final WebClient webClient;
    private final SlackConnectionRepository repository;

    private static final Logger logger = LoggerFactory.getLogger(SlackOAuthService.class);

    public SlackOAuthService(WebClient webClient, SlackConnectionRepository repository) {
        this.webClient = webClient;
        this.repository = repository;
    }

    @Value("${slack.client-id}")
    private String clientId;

    @Value("${slack.client-secret}")
    private String clientSecret;

    @Value("${slack.redirect-uri}")
    private String redirectUri;

    public void exchangeCode(String code, Long systemUserId) {
        Map response = webClient.post()
            .uri("https://slack.com/api/oauth.v2.access")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(BodyInserters.fromFormData("client_id", clientId)
                .with("client_secret", clientSecret)
                .with("code", code)
                .with("redirect_uri", redirectUri))
            .retrieve()
            .bodyToMono(Map.class)
            .block();

        if (response == null) {
            logger.error("Slack oauth response was null for code={}", code);
            throw new IllegalStateException("Empty response from Slack OAuth API");
        }

        Object okObj = response.get("ok");
        boolean ok = okObj instanceof Boolean ? (Boolean) okObj : "true".equals(String.valueOf(okObj));
        if (!ok) {
            Object err = response.get("error");
            logger.error("Slack oauth failed: {}", err);
            throw new IllegalStateException("Slack OAuth failed: " + String.valueOf(err));
        }

        String accessToken = (String) response.get("access_token");
        if (accessToken == null) {
            logger.error("No access_token in Slack response: {}", response);
            throw new IllegalStateException("Missing access_token in Slack OAuth response");
        }

        Map authedUser = (Map) response.get("authed_user");
        if (authedUser == null) {
            logger.error("No authed_user in Slack response: {}", response);
            throw new IllegalStateException("Missing authed_user in Slack OAuth response");
        }

        String slackUserId = (String) authedUser.get("id");
        if (slackUserId == null) {
            logger.error("No id in authed_user: {}", authedUser);
            throw new IllegalStateException("Missing user id in Slack OAuth response");
        }

        SlackConnection conn = new SlackConnection();
        conn.setSystemUserId(systemUserId);
        conn.setSlackUserId(slackUserId);
        conn.setAccessToken(accessToken);

        repository.save(conn);
    }

    public String openConversation(String accessToken, String slackUserId) {

        Map response = webClient.post()
                .uri("https://slack.com/api/conversations.open")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData("users", slackUserId))
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        Map channel = (Map) response.get("channel");
        return (String) channel.get("id");
    }

    public void sendMessage(String accessToken, String channelId, String text) {

        Map response = webClient.post()
                .uri("https://slack.com/api/chat.postMessage")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "channel", channelId,
                        "text", text
                ))
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        System.out.println(response);
    }


}
