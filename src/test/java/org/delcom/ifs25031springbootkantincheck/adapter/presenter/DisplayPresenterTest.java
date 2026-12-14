package org.delcom.ifs25031springbootkantincheck.adapter.presenter;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AvailabilityStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.DailyMenuStatus;
import org.delcom.ifs25031springbootkantincheck.domain.entity.PeriodStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class DisplayPresenterTest {

    @Test
    void rupiahUsesDotAsThousandSeparator() {
        assertThat(DisplayPresenter.rupiah(15000)).isEqualTo("Rp15.000");
        assertThat(DisplayPresenter.rupiah(1500000)).isEqualTo("Rp1.500.000");
        assertThat(DisplayPresenter.rupiah(0)).isEqualTo("Rp0");
    }

    @Test
    void longDateHandlesBlankValidAndInvalidInput() {
        assertThat(DisplayPresenter.longDate(null)).isEqualTo("-");
        assertThat(DisplayPresenter.longDate("  ")).isEqualTo("-");
        assertThat(DisplayPresenter.longDate("2026-12-14")).isEqualTo("Senin, 14 Desember 2026");
        assertThat(DisplayPresenter.longDate("bukan-tanggal")).isEqualTo("bukan-tanggal");
    }

    @Test
    void shortDateHandlesBlankValidAndInvalidInput() {
        assertThat(DisplayPresenter.shortDate(null)).isEqualTo("-");
        assertThat(DisplayPresenter.shortDate("")).isEqualTo("-");
        assertThat(DisplayPresenter.shortDate("2026-12-14")).isEqualTo("14 Des 2026");
        assertThat(DisplayPresenter.shortDate("2026-05-01")).isEqualTo("1 Mei 2026");
        assertThat(DisplayPresenter.shortDate("salah")).isEqualTo("salah");
    }

    @Test
    void timeWibConvertsInstantOrReturnsPlaceholder() {
        assertThat(DisplayPresenter.timeWib(null)).isEqualTo("--:--");
        assertThat(DisplayPresenter.timeWib(Instant.parse("2026-12-14T05:30:00Z")))
                .isEqualTo("12:30");
    }

    @Test
    void initialsTakesFirstTwoWords() {
        assertThat(DisplayPresenter.initials(null)).isEqualTo("?");
        assertThat(DisplayPresenter.initials("   ")).isEqualTo("?");
        assertThat(DisplayPresenter.initials("budi")).isEqualTo("B");
        assertThat(DisplayPresenter.initials("budi santoso")).isEqualTo("BS");
        assertThat(DisplayPresenter.initials("  ani  budi  citra ")).isEqualTo("AB");
    }

    @Test
    void statusLabelsMapEnumValues() {
        assertThat(DisplayPresenter.availabilityLabel(AvailabilityStatus.TERSEDIA))
                .isEqualTo("Tersedia");
        assertThat(DisplayPresenter.availabilityLabel(AvailabilityStatus.HABIS))
                .isEqualTo("Habis");
        assertThat(DisplayPresenter.dailyMenuLabel(DailyMenuStatus.AKTIF)).isEqualTo("Aktif");
        assertThat(DisplayPresenter.dailyMenuLabel(DailyMenuStatus.NONAKTIF))
                .isEqualTo("Nonaktif");
        assertThat(DisplayPresenter.periodLabel(PeriodStatus.OPEN)).isEqualTo("Dibuka");
        assertThat(DisplayPresenter.periodLabel(PeriodStatus.CLOSED)).isEqualTo("Ditutup");
    }

    @Test
    void signedPercentAndSourceLabel() {
        assertThat(DisplayPresenter.signedPercent(5)).isEqualTo("+5%");
        assertThat(DisplayPresenter.signedPercent(0)).isEqualTo("+0%");
        assertThat(DisplayPresenter.signedPercent(-3)).isEqualTo("-3%");
        assertThat(DisplayPresenter.sourceLabel("GEMINI")).isEqualTo("Gemini AI");
        assertThat(DisplayPresenter.sourceLabel("openai")).isEqualTo("Statistik Lokal");
        assertThat(DisplayPresenter.sourceLabel(null)).isEqualTo("Statistik Lokal");
    }
}
