package software.ulpgc.application.usecases;

import software.ulpgc.application.ports.CalculateSeries;
import software.ulpgc.domain.InvalidSizeException;
import software.ulpgc.domain.Series;

import java.util.List;

public class CalculateSeriesUseCase implements CalculateSeries {

    private final int MIN_SIZE = 1;
    private final int MAX_SIZE = 90;

    @Override
    public Series calculate(int serieLength) {
        if(serieLength < MIN_SIZE || serieLength > MAX_SIZE) {
            throw new InvalidSizeException("Number of series length must be between 1 and 90");
        }
        long current = 0L;
        long next = 1L;
        Series series = new Series(List.of());

        for(int i = 0; i < serieLength; i++) {
            series = series.add(current);
            long value = current + next;
            current = next;
            next = value;
        }
        return series;
    }
}
