package emi.booking.api;

import emi.booking.api.dto.BookingDates;
import emi.booking.api.dto.BookingRequest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingApiIT {

    // Attributs d'instance : JUnit crée un nouvel objet par test, donc rien n'est partagé
    private Integer bookingId;
    private String bookingFirstname;
    // Seconde réservation, utilisée uniquement par API-03
    private Integer otherBookingId;
    private String otherFirstname;

    // nettoyage

    @AfterEach
    void cleanBooking() {
        try {
            deleteIfOwned(bookingId, bookingFirstname);
        } finally {
            deleteIfOwned(otherBookingId, otherFirstname);
        }
    }

    @Test
    @Tag("smoke")
    void shouldReachApi() {
        given().spec(ApiConfig.requestSpec())
        .when().get("/ping")
        .then().log().ifValidationFails().statusCode(201);
    }

    // création 
    @Test
    void shouldCreateAndGetBooking() {
        BookingRequest request = newRequest();

        Response response = createBooking(request);

        assertBooking(response.then().log().ifValidationFails(), "booking.", request);
        assertBooking(getBooking(bookingId).statusCode(200), "", request);
    }

    // filtrage
    @Test
    void shouldFilterBookingsByFirstname() {
        BookingRequest request = newRequest();
        createBooking(request);
        BookingRequest other = newRequest();
        otherFirstname = other.firstname();
        otherBookingId = postBooking(other).path("bookingid");

        given().spec(ApiConfig.requestSpec())
                .queryParam("firstname", request.firstname())
        .when().get("/booking")
        .then().log().ifValidationFails()
                .statusCode(200)
                .body("bookingid", hasItem(bookingId))
                .body("bookingid", not(hasItem(otherBookingId)));
    }

    // remplacement complet (PUT)
    @Test
    void shouldReplaceBooking() {
        BookingRequest initial = newRequest();
        createBooking(initial);
        checkOwnership();
        BookingRequest updated = new BookingRequest(initial.firstname(), "TP5-PUT", 800, false,
                new BookingDates("2027-04-01", "2027-04-05"), "Dinner");

        given().spec(ApiConfig.requestSpec())
                .cookie("token", obtainToken())
                .pathParam("id", bookingId)
                .body(updated)
        .when().put("/booking/{id}")
        .then().log().ifValidationFails().statusCode(200);

        assertBooking(getBooking(bookingId).statusCode(200), "", updated);
    }

    // jeton invalide
    @ParameterizedTest(name = "jeton = \"{0}\" -> 403")
    @ValueSource(strings = {"", "jeton-invalide"})
    void shouldRejectUpdateWithoutValidToken(String token) {
        BookingRequest initial = newRequest();
        createBooking(initial);
        checkOwnership();
        BookingRequest updated = new BookingRequest(initial.firstname(), "Pirate", 1, false,
                new BookingDates("2027-05-01", "2027-05-02"), "None");
        RequestSpecification put = given().spec(ApiConfig.requestSpec())
                .pathParam("id", bookingId)
                .body(updated);
        if (!token.isEmpty()) {
            put.cookie("token", token);
        }

        put.when().put("/booking/{id}")
           .then().log().ifValidationFails().statusCode(403);

        assertBooking(getBooking(bookingId).statusCode(200), "", initial);
    }

    // suppression
    @Test
    void shouldDeleteBooking() {
        createBooking(newRequest());
        checkOwnership();

        deleteBooking(bookingId).statusCode(201);

        getBooking(bookingId).statusCode(404);
    }

    @Test
    void shouldPatchOnlyAdditionalNeeds() {
        BookingRequest initial = newRequest();
        createBooking(initial);
        checkOwnership();

        given().spec(ApiConfig.requestSpec())
                .cookie("token", obtainToken())
                .pathParam("id", bookingId)
                .body(Map.of("additionalneeds", "Lunch"))
        .when().patch("/booking/{id}")
        .then().log().ifValidationFails().statusCode(200);

        BookingRequest expected = new BookingRequest(initial.firstname(), initial.lastname(),
                initial.totalprice(), initial.depositpaid(), initial.bookingdates(), "Lunch");
        assertBooking(getBooking(bookingId).statusCode(200), "", expected);
    }

    // liste des réservations
    @Test
    @Tag("smoke")
    void shouldListBookings() {
        given().spec(ApiConfig.requestSpec())
        .when().get("/booking")
        .then().log().ifValidationFails()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("$", instanceOf(List.class));
    }

    // Étape 6.2 : contrat JSON + exigences métier
    @Test
    void shouldMatchBookingSchema() {
        BookingRequest request = newRequest();
        createBooking(request);

        getBooking(bookingId)
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body(matchesJsonSchemaInClasspath("schemas/booking-schema.json"))
                .body("totalprice", equalTo(request.totalprice()))
                .body("bookingdates.checkin", equalTo(request.bookingdates().checkin()))
                .body("bookingdates.checkout", equalTo(request.bookingdates().checkout()));
    }


    private static BookingRequest newRequest() {
        return new BookingRequest("EMI-G01-" + UUID.randomUUID(), "TP5", 700, true,
                new BookingDates("2027-03-10", "2027-03-17"), "Breakfast");
    }

    private static Response postBooking(BookingRequest request) {
        Response response = given().spec(ApiConfig.requestSpec()).body(request)
                .when().post("/booking");
        response.then().log().ifValidationFails()
                .statusCode(200)
                .body("bookingid", notNullValue());
        return response;
    }

    /** Crée la réservation du test et mémorise son id et son prénom pour le nettoyage. */
    private Response createBooking(BookingRequest request) {
        bookingFirstname = request.firstname();
        Response response = postBooking(request);
        bookingId = response.path("bookingid");
        return response;
    }

    private static ValidatableResponse getBooking(Integer id) {
        return given().spec(ApiConfig.requestSpec()).pathParam("id", id)
                .when().get("/booking/{id}")
                .then().log().ifValidationFails();
    }

    private static String obtainToken() {
        return given().spec(ApiConfig.requestSpec())
                // Identifiants publics de démonstration, donnés par l'énoncé
                .body(Map.of("username", "admin", "password", "password123"))
        .when().post("/auth")
        .then().log().ifValidationFails()
                .statusCode(200)
                .body("token", not(emptyOrNullString()))
                .extract().path("token");
    }

    private static ValidatableResponse deleteBooking(Integer id) {
        return given().spec(ApiConfig.requestSpec())
                .cookie("token", obtainToken())
                .pathParam("id", id)
                .when().delete("/booking/{id}")
                .then().log().ifValidationFails();
    }

    /** Vérifie que la réservation porte bien notre prénom unique avant de la modifier. */
    private void checkOwnership() {
        getBooking(bookingId).statusCode(200).body("firstname", equalTo(bookingFirstname));
    }

    private static void deleteIfOwned(Integer id, String firstname) {
        if (id == null) {
            return; // rien n'a été créé
        }
        Response current = getBooking(id).extract().response();
        if (current.statusCode() == 404) {
            return; // déjà supprimée par le test
        }
        assertEquals(200, current.statusCode());
        assertEquals(firstname, current.path("firstname"),
                "Cette réservation n'appartient pas au scénario : suppression annulée");
        deleteBooking(id).statusCode(201);
        getBooking(id).statusCode(404);
    }

    /** Compare tous les champs ; prefix = "booking." pour la réponse du POST, "" pour le GET. */
    private static void assertBooking(ValidatableResponse response, String prefix,
                                      BookingRequest expected) {
        response.contentType(ContentType.JSON)
                .body(prefix + "firstname", equalTo(expected.firstname()))
                .body(prefix + "lastname", equalTo(expected.lastname()))
                .body(prefix + "totalprice", equalTo(expected.totalprice()))
                .body(prefix + "depositpaid", equalTo(expected.depositpaid()))
                .body(prefix + "bookingdates.checkin", equalTo(expected.bookingdates().checkin()))
                .body(prefix + "bookingdates.checkout", equalTo(expected.bookingdates().checkout()))
                .body(prefix + "additionalneeds", equalTo(expected.additionalneeds()));
    }
}
