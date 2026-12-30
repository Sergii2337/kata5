package software.ulpgc;

import software.ulpgc.application.ports.CalculateSeries;
import software.ulpgc.application.usecases.CalculateSeriesUseCase;
import software.ulpgc.infrastructure.adapters.in.FibonacciWebService;
import software.ulpgc.infrastructure.adapters.out.ConsulRegistry;

import java.io.IOException;

public class Main {

    static void main(String[] args) {
        String id = args[0];
        int port = Integer.parseInt(args[1]);
        String serviceName = args[2];

        CalculateSeries calculateSeries = new CalculateSeriesUseCase();
        FibonacciWebService webService = new FibonacciWebService(calculateSeries, id);
        webService.start(port);

        register(new ConsulRegistry(id, serviceName, port), id);
    }

    private static void register(ConsulRegistry registry, String id) {
        try {
            registry.register();
            System.out.println("Registered in Consul: " + id);
        } catch (IOException | InterruptedException e) {
            System.err.println("Could not register " + id + " in Consul. Check that Consul is running. Cause: " + e);
            System.exit(1);
        }
    }
}
