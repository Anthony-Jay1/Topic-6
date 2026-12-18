package com.example.studentevaluation.report;

import com.example.studentevaluation.scoring.ScoreService;
import com.example.studentevaluation.scoring.StudentScore;
import com.example.studentevaluation.security.AppUserDetails;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Aggregates period statistics and produces the Excel (.xlsx) export.
 * Both operations reuse the scoring module's ranked, class-scoped totals so the
 * numbers in the report always match what a reviewer sees on screen.
 */
@Service
public class ReportService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final ScoreService scoreService;

    public ReportService(ScoreService scoreService) {
        this.scoreService = scoreService;
    }

    public StatisticsOverview statistics(AppUserDetails operator, Long periodId) {
        List<StudentScore> scores = scoreService.ranking(operator, periodId);
        int n = scores.size();
        BigDecimal sum = scores.stream().map(StudentScore::total).reduce(ZERO, BigDecimal::add);
        BigDecimal average = n == 0 ? ZERO : sum.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP);
        BigDecimal highest = scores.stream().map(StudentScore::total).max(Comparator.naturalOrder()).orElse(ZERO);
        BigDecimal lowest = scores.stream().map(StudentScore::total).min(Comparator.naturalOrder()).orElse(ZERO);
        BigDecimal bonusSum = scores.stream()
                .map(s -> s.bonusPoints() == null ? ZERO : s.bonusPoints())
                .reduce(ZERO, BigDecimal::add);
        BigDecimal deductionSum = scores.stream()
                .map(s -> s.deductionPoints() == null ? ZERO : s.deductionPoints())
                .reduce(ZERO, BigDecimal::add);

        Map<Long, List<StudentScore>> byClass = scores.stream()
                .collect(Collectors.groupingBy(StudentScore::classId));
        List<ClassStat> classStats = byClass.entrySet().stream()
                .map(e -> {
                    List<StudentScore> cs = e.getValue();
                    BigDecimal csum = cs.stream().map(StudentScore::total).reduce(ZERO, BigDecimal::add);
                    BigDecimal cavg = cs.isEmpty() ? ZERO
                            : csum.divide(BigDecimal.valueOf(cs.size()), 2, RoundingMode.HALF_UP);
                    return new ClassStat(e.getKey(), cs.get(0).className(), cs.size(), cavg);
                })
                .sorted(Comparator.comparing(ClassStat::classId))
                .toList();

        return new StatisticsOverview(periodId, n, average, highest, lowest,
                bonusSum, deductionSum, classStats);
    }

    public byte[] exportScores(AppUserDetails operator, Long periodId) {
        List<StudentScore> ranked = scoreService.ranking(operator, periodId);
        String[] headers = {"Rank", "Student Number", "Name", "Class",
                "Base Score", "Bonus Points", "Deductions", "Total"};
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Scores");
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
            }
            int rowIndex = 1;
            for (StudentScore s : ranked) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(s.rank());
                row.createCell(1).setCellValue(s.studentNumber());
                row.createCell(2).setCellValue(s.studentName());
                row.createCell(3).setCellValue(s.className());
                row.createCell(4).setCellValue(s.baseScore() == null ? 0.0 : s.baseScore().doubleValue());
                row.createCell(5).setCellValue(s.bonusPoints() == null ? 0.0 : s.bonusPoints().doubleValue());
                row.createCell(6).setCellValue(s.deductionPoints() == null ? 0.0 : s.deductionPoints().doubleValue());
                row.createCell(7).setCellValue(s.total().doubleValue());
            }
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate Excel export", e);
        }
    }
}
