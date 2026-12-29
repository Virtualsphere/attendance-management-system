package com.virtualsphere.attendance.backend.controller;

import com.virtualsphere.attendance.backend.service.DoorService;
import com.virtualsphere.attendance.backend.service.DoorService.TagRead;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The URL entered in the door reader's auto (active) mode. Message format, verified on a UDM9R:
 * {"reader_name", "event_type", "event_data"} with event_type heart_beat, sync_time_req, tag_read or
 * tag_coming. The reader uploads nothing until its sync_time_req is answered with a sync_time command,
 * and repeats a message that was not answered with 200.
 */
@Hidden
@RestController
@RequiredArgsConstructor
public class IngestController {

    private static final Logger log = LoggerFactory.getLogger(IngestController.class);
    /** The reader's clock runs free after a sync, so it is set again now and then through a heartbeat reply. */
    private static final Duration RESYNC_AFTER = Duration.ofHours(1);

    private final DoorService doorService;
    private final ObjectMapper json;
    private volatile Instant lastSync = Instant.EPOCH;

    @PostMapping("/ingest/{token}")
    public ResponseEntity<String> receive(@PathVariable String token, @RequestBody(required = false) byte[] body,
                                          HttpServletRequest request) {
        Instant arrivedAt = Instant.now();
        try {
            if (!doorService.isValidToken(token)) {
                log.warn("Door reader message with a wrong URL token from {}", request.getRemoteAddr());
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
            JsonNode message = parse(body);
            if (message == null || !message.isObject()) {
                log.warn("Unreadable door reader message from {}", request.getRemoteAddr());
                return reply(""); // accepting it stops the reader from sending the same garbage forever
            }
            String event = message.path("event_type").asText("");
            doorService.markSeen(request.getRemoteAddr(), message.path("reader_name").asText(null));
            switch (event) {
                case "sync_time_req" -> {
                    return reply(syncCommand());
                }
                case "heart_beat" -> {
                    return reply(arrivedAt.isAfter(lastSync.plus(RESYNC_AFTER)) ? syncCommand() : "");
                }
                case "tag_read", "tag_coming" -> doorService.process(tagReads(message.path("event_data")), arrivedAt);
                default -> log.debug("Ignored door reader event {}", event);
            }
            return reply("");
        } catch (RuntimeException e) {
            // Nothing was stored: 503 makes the reader keep the data and send it again.
            log.error("Door reader message could not be stored", e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }

    private JsonNode parse(byte[] body) {
        try {
            return body == null ? null : json.readTree(body);
        } catch (IOException e) {
            return null;
        }
    }

    private String syncCommand() {
        lastSync = Instant.now();
        return "{\"command_type\":\"sync_time\",\"command_data\":" + lastSync.toEpochMilli() + "}";
    }

    private static ResponseEntity<String> reply(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }

    private static List<TagRead> tagReads(JsonNode data) {
        List<TagRead> reads = new ArrayList<>();
        for (JsonNode tag : data) {
            String epc = tag.path("ep").asText("").trim();
            if (!epc.isEmpty() && epc.length() <= 128) {
                reads.add(new TagRead(epc, tag.path("at").isNumber() ? tag.path("at").asInt() : null,
                        tag.path("ri").isNumber() ? tag.path("ri").asDouble() : null,
                        tag.path("ft").isNumber() ? tag.path("ft").asLong() : null,
                        tag.path("lt").isNumber() ? tag.path("lt").asLong() : null));
            }
        }
        return reads;
    }
}
