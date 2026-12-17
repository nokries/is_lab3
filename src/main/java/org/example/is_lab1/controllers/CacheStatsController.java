package org.example.is_lab1.controllers;

import org.example.is_lab1.infra.CacheStatsSettings;
import org.example.is_lab1.infra.HibernateStatisticsService;
import org.example.is_lab1.models.entity.Role;
import org.example.is_lab1.models.entity.User;
import org.hibernate.stat.Statistics;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;


@RestController
@RequestMapping("/api/cache-stats")
public class CacheStatsController {
    private final CacheStatsSettings settings;
    private final HibernateStatisticsService statsService;

    public CacheStatsController(CacheStatsSettings settings, HibernateStatisticsService statsService) {
        this.settings = settings;
        this.statsService = statsService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> get(@AuthenticationPrincipal User user) {
        requireAdmin(user);
        return ResponseEntity.ok(snapshot());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> set(@RequestParam boolean enabled,
                                                   @AuthenticationPrincipal User user) {
        requireAdmin(user);
        settings.setEnabled(enabled);
        return ResponseEntity.ok(snapshot());
    }

    private Map<String, Object> snapshot() {
        Statistics stats = statsService.getStatistics();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("loggingEnabled", settings.isEnabled());
        result.put("hits", stats.getSecondLevelCacheHitCount());
        result.put("misses", stats.getSecondLevelCacheMissCount());
        result.put("puts", stats.getSecondLevelCachePutCount());
        return result;
    }

    private static void requireAdmin(User user) {
        if (user == null || user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Доступно только администратору");
        }
    }
}
