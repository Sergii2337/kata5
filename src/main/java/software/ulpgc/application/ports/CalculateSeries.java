package software.ulpgc.application.ports;

import software.ulpgc.domain.Series;

public interface CalculateSeries {
    Series calculate(int serieLength);
}
