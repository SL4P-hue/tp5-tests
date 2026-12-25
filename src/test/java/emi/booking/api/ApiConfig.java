package emi.booking.api;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/** Configuration commune à toutes les requêtes vers l'API Restful Booker. */
public class ApiConfig {

    private ApiConfig() {
    }

    public static RequestSpecification requestSpec() {
        HttpClientConfig http = HttpClientConfig.httpClientConfig()
                .setParam("http.connection.timeout", 5000)   // connexion : 5 s
                .setParam("http.socket.timeout", 10000);     // lecture : 10 s
        return new RequestSpecBuilder()
                // URL externalisée : -DbaseUrl=... pour changer d'environnement
                .setBaseUri(System.getProperty("baseUrl",
                        "https://restful-booker.herokuapp.com"))
                .setConfig(RestAssuredConfig.config().httpClient(http))
                .setContentType(ContentType.JSON)
                // Valeur exacte : ContentType.JSON enverrait aussi "application/javascript, ..."
                // et l'API répondrait 418 au POST /booking
                .setAccept("application/json")
                .build();
    }
}
