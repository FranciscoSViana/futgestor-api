package com.futgestorapi.shared.adapter.in.web.mapper;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class YearMonthWebMapperTest {

    @Test
    void parsesAndFormatsTheMonthText() {
        assertThat(YearMonthWebMapper.parse("2027-01")).isEqualTo(YearMonth.of(2027, 1));
        assertThat(YearMonthWebMapper.format(YearMonth.of(2027, 1))).isEqualTo("2027-01");
    }

    @Test
    void nullStaysNullAndThePatternRejectsInvalidMonths() {
        assertThat(YearMonthWebMapper.parse(null)).isNull();
        assertThat(YearMonthWebMapper.format(null)).isNull();
        assertThat("2027-01").matches(YearMonthWebMapper.PATTERN);
        assertThat("2027-13").doesNotMatch(YearMonthWebMapper.PATTERN);
        assertThat("2027-1").doesNotMatch(YearMonthWebMapper.PATTERN);
        assertThat("27-01").doesNotMatch(YearMonthWebMapper.PATTERN);
    }
}
