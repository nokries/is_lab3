package org.example.is_lab1.aop;

import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Aspect;
import org.example.is_lab1.infra.CacheStatsSettings;
import org.example.is_lab1.infra.HibernateStatisticsService;
import org.hibernate.stat.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;


@Aspect
@Component
public class L2CacheStatsAspect {
    private static final Logger log = LoggerFactory.getLogger("L2CACHE");

    private final HibernateStatisticsService statsService;
    private final CacheStatsSettings settings;

    public L2CacheStatsAspect(HibernateStatisticsService statsService, CacheStatsSettings settings) {
        this.statsService = statsService;
        this.settings = settings;
    }

    @After("within(@org.springframework.stereotype.Repository *)")
    public void logStats() {
        if (!settings.isEnabled()) {
            return;
        }
        Statistics stats = statsService.getStatistics();
        long hits = stats.getSecondLevelCacheHitCount();
        long misses = stats.getSecondLevelCacheMissCount();
        long total = hits + misses;
        log.info("L2 cache: hits={}, misses={}, puts={}, hit ratio={}",
                hits, misses, stats.getSecondLevelCachePutCount(),
                total == 0 ? "n/a" : String.format("%.1f%%", 100.0 * hits / total));
    }
}
