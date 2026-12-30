package software.ulpgc.infrastructure.adapters.in;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.application.ports.CalculateSeries;
import software.ulpgc.domain.InvalidSizeException;
import software.ulpgc.domain.Series;

public class FibonacciWebService {

    private static final int BAD_REQUEST = 400;

    private final CalculateSeries calculateSeries;
    private final String id;

    public FibonacciWebService(CalculateSeries calculateSeries, String copyName) {
        this.calculateSeries = calculateSeries;
        this.id = copyName;
    }

    public void start(int port) {
        Javalin.create(this::init).start(port);
    }

    private void init(JavalinConfig config) {
        config.routes.get("/health", this::health);
        config.routes.get("/", this::calculate);
        config.routes.exception(InvalidSizeException.class, (e, ctx) -> badRequest(ctx, e.getMessage()));
        config.routes.exception(NumberFormatException.class, (e, ctx) -> badRequest(ctx, "Parameter n must be a whole number"));
    }

    private void calculate(Context ctx){
        Series series = calculateSeries.calculate(Integer.parseInt(ctx.queryParam("n")));
        ctx.header("X-Node", id);
        ctx.contentType("application/json");
        String result = new Gson().toJson(series);
        ctx.result(result);
    }


    private void health(Context ctx) {
        ctx.result("OK");
    }

    private void badRequest(Context ctx, String message) {
        ctx.status(BAD_REQUEST);
        ctx.contentType("application/json");
        ctx.result(new Gson().toJson(new ErrorResponse(message)));
    }

    private record ErrorResponse(String error) {
    }

}
