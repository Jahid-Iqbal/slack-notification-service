package org.sms.slacknotification.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.sms.slacknotification.entity.SlackConnection;
import org.sms.slacknotification.repo.SlackConnectionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.sms.slacknotification.service.SlackOAuthService;

import java.io.IOException;

@RestController
@RequestMapping("/slack")
public class SlackOAuthController {

    SlackConnectionRepository repository;
    private final SlackOAuthService slackOAuthService;

    public SlackOAuthController(SlackOAuthService slackOAuthService,SlackConnectionRepository repository ) {
        this.slackOAuthService = slackOAuthService;
        this.repository = repository;
    }

    @Value("${slack.client-id}")
    private String clientId;

    @Value("${slack.redirect-uri}")
    private String redirectUri;

    @GetMapping("/connect")
    public void connectSlack(
            @RequestParam Long userId,
            HttpServletResponse response) throws IOException {

        String url = "https://slack.com/oauth/v2/authorize" +
                "?client_id=" + clientId +
                "&scope=chat:write,im:write,users:read" +
                "&redirect_uri=" + redirectUri +
                "&state=" + userId;

        response.sendRedirect(url);
    }
    @GetMapping("/callback")
    public String callback(
            @RequestParam String code,
            @RequestParam String state) {

        slackOAuthService.exchangeCode(code, Long.valueOf(state));
        return "Slack connected successfully!";
    }

    @GetMapping("/test-message")
    public String testMessage() {

        SlackConnection conn = repository.findBySystemUserId(1L).orElseThrow();

        String channelId =
                slackOAuthService.openConversation(conn.getAccessToken(),
                        conn.getSlackUserId());

        slackOAuthService.sendMessage(conn.getAccessToken(),
                channelId,
                "Test message from Spring Boot");

        return "Message sent!";
    }


}
