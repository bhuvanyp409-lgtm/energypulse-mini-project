package com.bhuvan.energypulse.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.bhuvan.energypulse.model.FeatureRow;
import com.bhuvan.energypulse.model.MeterReading;

final class Features {

    private Features() {
    }

    /** Takes readings oldest first. Leaves out any with no other reading in the 60 minutes before it. */
    static List<FeatureRow> from(List<MeterReading> readings) {
        List<FeatureRow> rows = new ArrayList<>();
        int first = 0;
        double sum = 0;
        for (int i = 0; i < readings.size(); i++) {
            MeterReading reading = readings.get(i);
            LocalDateTime time = reading.timestamp();
            while (first < i && readings.get(first).timestamp().isBefore(time.minusHours(1))) {
                sum -= readings.get(first).kw();
                first++;
            }
            if (first == i) {
                sum = 0;
            } else {
                rows.add(new FeatureRow(time.getHour(), time.getMonthValue(), time.getDayOfWeek().getValue(),
                        sum / (i - first), reading.kw()));
            }
            sum += reading.kw();
        }
        return rows;
    }
}
