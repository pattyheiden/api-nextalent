package com.nextalent.meeting;

import com.nextalent.common.ApiException;
import com.nextalent.meeting.MeetingDtos.VideoRoom;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class VideoRooms {

    private static final Logger log = LoggerFactory.getLogger(VideoRooms.class);

    private final String apiKey;
    private final String fixedRoomUrl;
    private final RestClient client;

    public VideoRooms(
            @Value("${app.video.daily-api-key:}") String apiKey,
            @Value("${app.video.room-url:}") String fixedRoomUrl,
            @Value("${app.video.daily-api-url:https://api.daily.co/v1}") String apiUrl
    ) {
        this.apiKey = apiKey.trim();
        this.fixedRoomUrl = fixedRoomUrl.trim();
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.client = RestClient.builder()
                .baseUrl(apiUrl)
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + this.apiKey)
                .build();
    }

    public VideoRoom open(String code, String userName, CallRole role, Instant closesAt) {
        if (apiKey.isEmpty()) {
            return new VideoRoom(fixedRoomUrl.isEmpty() ? null : fixedRoomUrl, null);
        }
        try {
            String roomUrl = prepareRoom(code, closesAt.getEpochSecond());
            Map<String, Object> access = new HashMap<>(Map.of(
                    "room_name", roomName(code),
                    "user_name", userName,
                    "is_owner", role == CallRole.HOST,
                    "knocking", role == CallRole.GUEST,
                    "exp", closesAt.getEpochSecond()
            ));
            if (role == CallRole.MEMBER) {
                access.put("permissions", Map.of("canAdmin", List.of("participants")));
            }
            Map<?, ?> token = post("/meeting-tokens", Map.of("properties", access));
            return new VideoRoom(roomUrl, (String) token.get("token"));
        } catch (RestClientException ex) {
            log.warn("Video provider failed: {}", ex.getClass().getSimpleName());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "DEPENDENCY_UNAVAILABLE",
                    "Video provider is unavailable", Map.of("reason", "VIDEO_UNAVAILABLE"));
        }
    }

    public void close(String code) {
        if (apiKey.isEmpty()) {
            return;
        }
        try {
            client.delete().uri("/rooms/{name}", roomName(code)).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            log.debug("Video room was never opened");
        } catch (RestClientException ex) {
            log.warn("Could not close video room: {}", ex.getClass().getSimpleName());
        }
    }

    private String prepareRoom(String code, long closesAt) {
        Map<String, Object> properties = Map.of(
                "exp", closesAt,
                "eject_at_room_exp", true,
                "enable_knocking", true
        );
        String name = roomName(code);
        Map<String, Object> room = Map.of("privacy", "private", "properties", properties);
        try {
            return (String) post("/rooms/" + name, room).get("url");
        } catch (HttpClientErrorException.NotFound missing) {
            try {
                return (String) post("/rooms", Map.of("name", name, "privacy", "private", "properties", properties))
                        .get("url");
            } catch (HttpClientErrorException.BadRequest alreadyCreated) {
                return (String) post("/rooms/" + name, room).get("url");
            }
        }
    }

    private Map<?, ?> post(String path, Map<String, Object> body) {
        Map<?, ?> response = client.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
        if (response == null) {
            throw new RestClientException("Empty response");
        }
        return response;
    }

    private String roomName(String code) {
        return "nextalent-" + code;
    }
}
