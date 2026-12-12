package com.web.geosus.api;

import com.web.geosus.game.service.ApiService;

import java.util.List;

public class ApiLocations {

    public static final List<ApiService.Location> LOCATIONS = List.of(
            new ApiService.Location("Tirana", 41.3275, 19.8187),          // Albanien
            new ApiService.Location("Andorra la Vella", 42.5063, 1.5218), // Andorra
            new ApiService.Location("Brüssel", 50.8503, 4.3517),          // Belgien
            new ApiService.Location("Minsk", 53.9006, 27.5590),           // Belarus
            new ApiService.Location("Sarajevo", 43.8563, 18.4131),        // Bosnien und Herzegowina
            new ApiService.Location("Sofia", 42.6977, 23.3219),           // Bulgarien
            new ApiService.Location("Kopenhagen", 55.6761, 12.5683),      // Dänemark
            new ApiService.Location("Berlin", 52.5200, 13.4050),          // Deutschland
            new ApiService.Location("Tallinn", 59.4370, 24.7536),         // Estland
            new ApiService.Location("Helsinki", 60.1699, 24.9384),        // Finnland
            new ApiService.Location("Paris", 48.8566, 2.3522),            // Frankreich
            new ApiService.Location("Athen", 37.9838, 23.7275),           // Griechenland
            new ApiService.Location("Dublin", 53.3498, -6.2603),          // Irland
            new ApiService.Location("Reykjavík", 64.1466, -21.9426),      // Island
            new ApiService.Location("Rom", 41.9028, 12.4964),             // Italien
            new ApiService.Location("Pristina", 42.6629, 21.1655),        // Kosovo (teilweise anerkannt)
            new ApiService.Location("Zagreb", 45.8150, 15.9819),          // Kroatien
            new ApiService.Location("Riga", 56.9496, 24.1052),            // Lettland
            new ApiService.Location("Vaduz", 47.1410, 9.5209),            // Liechtenstein
            new ApiService.Location("Vilnius", 54.6872, 25.2797),         // Litauen
            new ApiService.Location("Luxemburg", 49.6116, 6.1319),        // Luxemburg
            new ApiService.Location("Valletta", 35.8989, 14.5146),        // Malta
            new ApiService.Location("Chișinău", 47.0105, 28.8638),        // Moldau
            new ApiService.Location("Monaco", 43.7384, 7.4246),           // Monaco
            new ApiService.Location("Podgorica", 42.4304, 19.2594),       // Montenegro
            new ApiService.Location("Amsterdam", 52.3676, 4.9041),        // Niederlande
            new ApiService.Location("Skopje", 41.9981, 21.4254),          // Nordmazedonien
            new ApiService.Location("Oslo", 59.9139, 10.7522),            // Norwegen
            new ApiService.Location("Wien", 48.2082, 16.3738),            // Österreich
            new ApiService.Location("Warschau", 52.2297, 21.0122),        // Polen
            new ApiService.Location("Lissabon", 38.7223, -9.1393),        // Portugal
            new ApiService.Location("Bukarest", 44.4268, 26.1025),        // Rumänien
            new ApiService.Location("Moskau", 55.7558, 37.6173),          // Russland
            new ApiService.Location("San Marino", 43.9424, 12.4578),      // San Marino
            new ApiService.Location("Stockholm", 59.3293, 18.0686),       // Schweden
            new ApiService.Location("Bern", 46.9480, 7.4474),             // Schweiz
            new ApiService.Location("Belgrad", 44.7866, 20.4489),         // Serbien
            new ApiService.Location("Bratislava", 48.1486, 17.1077),      // Slowakei
            new ApiService.Location("Ljubljana", 46.0569, 14.5058),       // Slowenien
            new ApiService.Location("Madrid", 40.4168, -3.7038),          // Spanien
            new ApiService.Location("Prag", 50.0755, 14.4378),            // Tschechien
            new ApiService.Location("Kiew", 50.4501, 30.5234),            // Ukraine
            new ApiService.Location("Budapest", 47.4979, 19.0402),        // Ungarn
            new ApiService.Location("Vatikanstadt", 41.9029, 12.4534),    // Vatikanstadt
            new ApiService.Location("London", 51.5074, -0.1278),          // Vereinigtes Königreich
            new ApiService.Location("Nikosia", 35.1856, 33.3823)          // Zypern
    );
}
