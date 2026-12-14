package org.delcom.ifs25031springbootkantincheck.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class DomainDateUtilsTest {

    @Test
    void shiftDateAddsAndSubtractsDays() {
        assertThat(DomainDateUtils.shiftDate("2026-12-13", -6)).isEqualTo("2026-12-07");
        assertThat(DomainDateUtils.shiftDate("2026-12-31", 1)).isEqualTo("2027-01-01");
    }

    @Test
    void shortDayNameFollowsIndonesianNames() {
        assertThat(DomainDateUtils.getShortDayNameId("2026-12-07")).isEqualTo("Sen");
        assertThat(DomainDateUtils.getShortDayNameId("2026-12-13")).isEqualTo("Min");
    }

    @Test
    void longDateFormatUsesIndonesianLocale() {
        assertThat(DomainDateUtils.formatLongDateId("2026-12-13"))
                .isEqualTo("Minggu, 13 Desember 2026");
    }

    @Test
    void formatTimeConvertsToWib() {
        assertThat(DomainDateUtils.formatTimeWIB(
                Instant.parse("2026-12-13T03:05:00Z"))).isEqualTo("10:05");
        assertThat(DomainDateUtils.formatTimeWIB(null)).isEqualTo("--:--");
    }

    @Test
    void todayUsesWibZone() {
        assertThat(DomainDateUtils.getTodayWIB()).hasSize(10);
        assertThat(DomainDateUtils.getCurrentTimeWIB()).hasSize(5);
    }
}
