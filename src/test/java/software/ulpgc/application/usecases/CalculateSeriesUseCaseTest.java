package software.ulpgc.application.usecases;

import org.junit.jupiter.api.Test;
import software.ulpgc.application.ports.CalculateSeries;
import software.ulpgc.domain.InvalidSizeException;
import software.ulpgc.domain.Series;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalculateSeriesUseCaseTest {

    private final CalculateSeries calculateSeries = new CalculateSeriesUseCase();

    @Test
    void firstNumbersOfTheSeriesAreCorrect() {
        assertEquals(new Series(List.of(0L, 1L, 1L, 2L, 3L, 5L, 8L)), calculateSeries.calculate(7));
    }

    @Test
    void minimumSizeReturnsOnlyZero() {
        assertEquals(new Series(List.of(0L)), calculateSeries.calculate(1));
    }

    @Test
    void maximumSizeIsCalculatedWithoutOverflow() {
        List<Long> numbers = calculateSeries.calculate(90).seriesNumber();

        assertEquals(90, numbers.size());
        assertEquals(1779979416004714189L, numbers.getLast());
    }

    @Test
    void sizesOutOfRangeAreRejected() {
        assertThrows(InvalidSizeException.class, () -> calculateSeries.calculate(-1));
        assertThrows(InvalidSizeException.class, () -> calculateSeries.calculate(0));
        assertThrows(InvalidSizeException.class, () -> calculateSeries.calculate(91));
    }

    @Test
    void addingANumberDoesNotChangeTheOriginalSeries() {
        Series original = new Series(List.of(0L));

        Series longer = original.add(1L);

        assertEquals(List.of(0L), original.seriesNumber());
        assertEquals(List.of(0L, 1L), longer.seriesNumber());
    }
}
