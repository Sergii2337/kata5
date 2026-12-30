package software.ulpgc.domain;

import java.util.ArrayList;
import java.util.List;

public record Series(List<Long> seriesNumber) {
    public Series add(Long number) {
        List<Long> newSeriesNumber = new ArrayList<>(seriesNumber);
        newSeriesNumber.add(number);
        return new Series(newSeriesNumber);
    }
}
