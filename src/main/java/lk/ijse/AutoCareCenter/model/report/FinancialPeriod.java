package lk.ijse.AutoCareCenter.model.report;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

public enum FinancialPeriod {
    DAILY {
        @Override
        public LocalDate start(LocalDate date) {
            return date;
        }

        @Override
        public String label(LocalDate date) {
            return date.toString();
        }
    },
    MONTHLY {
        @Override
        public LocalDate start(LocalDate date) {
            return YearMonth.from(date).atDay(1);
        }

        @Override
        public String label(LocalDate date) {
            return date.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }
    },
    YEARLY {
        @Override
        public LocalDate start(LocalDate date) {
            return date.withDayOfYear(1);
        }

        @Override
        public String label(LocalDate date) {
            return Integer.toString(date.getYear());
        }
    };

    public abstract LocalDate start(LocalDate date);

    public abstract String label(LocalDate date);
}
