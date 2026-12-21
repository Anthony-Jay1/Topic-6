package com.example.studentevaluation.report;

import com.example.studentevaluation.scoring.ScoreService;
import com.example.studentevaluation.scoring.StudentScore;
import com.example.studentevaluation.security.AppUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock ScoreService scoreService;
    @InjectMocks ReportService service;

    private StudentScore score(long studentId, long classId, String className,
                               String total, String bonus, String deduction) {
        return new StudentScore(studentId, "Name " + studentId, "S00" + studentId, classId,
                className, 1L, null, new BigDecimal(bonus), new BigDecimal(bonus),
                new BigDecimal(deduction), new BigDecimal(total), 0);
    }

    @Test
    void statistics_aggregatesTotalsAndPerClassBreakdown() {
        AppUserDetails advisor = new AppUserDetails(2L, "advisor", "pw", "Advisor", true, List.of("ADVISOR"));
        when(scoreService.ranking(advisor, 1L)).thenReturn(List.of(
                score(1L, 1L, "Class 2401", "100", "20", "0"),
                score(2L, 1L, "Class 2401", "50", "5", "2"),
                score(3L, 2L, "Class 2402", "0", "0", "0")));

        StatisticsOverview stats = service.statistics(advisor, 1L);

        assertThat(stats.studentCount()).isEqualTo(3);
        assertThat(stats.averageTotal()).isEqualByComparingTo("50.00");
        assertThat(stats.highestTotal()).isEqualByComparingTo("100");
        assertThat(stats.lowestTotal()).isEqualByComparingTo("0");
        assertThat(stats.totalBonusPoints()).isEqualByComparingTo("25");
        assertThat(stats.totalDeductionPoints()).isEqualByComparingTo("2");

        assertThat(stats.byClass()).hasSize(2);
        ClassStat class1 = stats.byClass().get(0);
        assertThat(class1.classId()).isEqualTo(1L);
        assertThat(class1.studentCount()).isEqualTo(2);
        assertThat(class1.averageTotal()).isEqualByComparingTo("75.00");
    }
}
