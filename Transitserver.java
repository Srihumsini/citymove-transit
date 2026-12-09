import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// OOP Model: stores the details of one bus
class Bus {
    private int busNumber;
    private String route;
    private String from;
    private String destination;
    private int arrivalMinutes;
    private String crowdLevel;
    private double fare;

    public Bus(int busNumber, String route, String from,
               String destination, int arrivalMinutes,
               String crowdLevel, double fare) {
        this.busNumber = busNumber;
        this.route = route;
        this.from = from;
        this.destination = destination;
        this.arrivalMinutes = arrivalMinutes;
        this.crowdLevel = crowdLevel;
        this.fare = fare;
    }

    public int getBusNumber() { return busNumber; }
    public String getRoute() { return route; }
    public String getFrom() { return from; }
    public String getDestination() { return destination; }
    public int getArrivalMinutes() { return arrivalMinutes; }
    public String getCrowdLevel() { return crowdLevel; }
    public double getFare() { return fare; }

    public String toJson() {
        return "{\"busNumber\":" + busNumber
            + ",\"route\":\"" + route + "\""
            + ",\"from\":\"" + from + "\""
            + ",\"destination\":\"" + destination + "\""
            + ",\"arrivalMinutes\":" + arrivalMinutes
            + ",\"crowdLevel\":\"" + crowdLevel + "\""
            + ",\"fare\":" + fare + "}";
    }
}

// Service class: manages bus objects and provides search functionality
class TransitService {
    private List<Bus> buses = new ArrayList<>();

    public TransitService() {
        buses.add(new Bus(101, "Route 10", "Secunderabad",
            "Koti", 5, "Low", 25));
        buses.add(new Bus(205, "Route 25", "Miyapur",
            "Ameerpet", 12, "Medium", 35));
        buses.add(new Bus(310, "Route 18", "Mehdipatnam",
            "Lakdikapul", 8, "High", 30));
        buses.add(new Bus(415, "Route 30", "Kukatpally",
            "Hitech City", 15, "Low", 40));
        buses.add(new Bus(522, "Route 42", "LB Nagar",
            "Dilsukhnagar", 7, "Medium", 20));
        buses.add(new Bus(630, "Route 55", "Uppal",
            "Tarnaka", 10, "Low", 25));
    }

    public List<Bus> getAllBuses() {
        return buses;
    }

    public List<Bus> search(String from, String to) {
        List<Bus> result = new ArrayList<>();

        for (Bus bus : buses) {
            boolean fromMatch = from.isEmpty() ||
                bus.getFrom().toLowerCase().contains(from.toLowerCase());

            boolean toMatch = to.isEmpty() ||
                bus.getDestination().toLowerCase().contains(to.toLowerCase());

            if (fromMatch && toMatch) {
                result.add(bus);
            }
        }
        return result;
    }
}

// Main class: creates HTTP endpoints for the website
public class TransitServer {

    private static void send(HttpExchange exchange,
                             String contentType, String body)
            throws IOException {

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");

        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static String busListToJson(List<Bus> buses) {
        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < buses.size(); i++) {
            json.append(buses.get(i).toJson());

            if (i < buses.size() - 1) {
                json.append(",");
            }
        }
        return json.append("]").toString();
    }

    public static void main(String[] args) throws IOException {

        TransitService service = new TransitService();

        String portEnv = System.getenv("PORT");
int port = (portEnv != null) ? Integer.parseInt(portEnv) : 8080;
HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Website frontend
        server.createContext("/", exchange -> {
            byte[] page = Files.readAllBytes(Path.of("index.html"));

            send(exchange, "text/html; charset=UTF-8",
                new String(page, StandardCharsets.UTF_8));
        });

        // API endpoint: all buses
        server.createContext("/api/buses", exchange ->
            send(exchange, "application/json; charset=UTF-8",
                busListToJson(service.getAllBuses())));

        // API endpoint: search buses
        server.createContext("/api/search", exchange -> {

            String query = exchange.getRequestURI().getRawQuery();

            String from = "";
            String to = "";

            if (query != null) {
                for (String part : query.split("&")) {

                    String[] pair = part.split("=", 2);

                    if (pair.length == 2) {
                        String key = pair[0];

                        String value = URLDecoder.decode(
                            pair[1], StandardCharsets.UTF_8);

                        if (key.equals("from")) from = value;
                        if (key.equals("to")) to = value;
                    }
                }
            }

            send(exchange, "application/json; charset=UTF-8",
                busListToJson(service.search(from, to)));
        });

        // API endpoint: route information
        server.createContext("/api/routes", exchange -> {

            String routes = "["
                + "{\"number\":\"10\",\"name\":\"Secunderabad - Koti\",\"stops\":\"Secunderabad, Tank Bund, Abids, Koti\",\"frequency\":\"Every 15 min\"},"
                + "{\"number\":\"25\",\"name\":\"Miyapur - Ameerpet\",\"stops\":\"Miyapur, JNTU, Kukatpally, Ameerpet\",\"frequency\":\"Every 12 min\"},"
                + "{\"number\":\"18\",\"name\":\"Mehdipatnam - Lakdikapul\",\"stops\":\"Mehdipatnam, Tolichowki, Masab Tank, Lakdikapul\",\"frequency\":\"Every 20 min\"},"
                + "{\"number\":\"30\",\"name\":\"Kukatpally - Hitech City\",\"stops\":\"Kukatpally, KPHB, JNTU, Hitech City\",\"frequency\":\"Every 18 min\"}"
                + "]";

            send(exchange, "application/json; charset=UTF-8", routes);
        });

        // API endpoint: service alerts
        server.createContext("/api/alerts", exchange -> {

            String alerts = "["
                + "{\"type\":\"Service update\",\"message\":\"Sample demo: Route 25 may take a few extra minutes.\",\"time\":\"10:30 AM\"},"
                + "{\"type\":\"Information\",\"message\":\"Please keep your travel pass or ticket ready while boarding.\",\"time\":\"09:15 AM\"},"
                + "{\"type\":\"Travel tip\",\"message\":\"Choose buses marked Low crowd for a more comfortable journey.\",\"time\":\"08:45 AM\"}"
                + "]";

            send(exchange, "application/json; charset=UTF-8", alerts);
        });

        server.start();

        System.out.println("Public Transport Information System started.");
        System.out.println("Open http://localhost:8080 in your browser.");
        System.out.println("Demo data only - not connected to live GPS.");
    }
}