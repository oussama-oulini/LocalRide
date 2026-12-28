/*
 * Projet : LocalRide
 * Fichier : Constants.java
 * Description : Clés des données échangées entre activités (putExtra / getStringExtra) et valeurs des rôles
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

/**
 * Constantes partagées par toutes les activités du projet.
 * À utiliser pour éviter les fautes de frappe dans les clés des Intent.
 */
public final class Constants {

    private Constants() { }

    // Utilisateur connecté
    public static final String EXTRA_USERNAME = "username";
    public static final String EXTRA_ROLE = "role";
    public static final String EXTRA_EMAIL = "email";

    // Valeurs possibles du rôle
    public static final String ROLE_PASSAGER = "passager";
    public static final String ROLE_CHAUFFEUR = "chauffeur";

    // Identifiants Firestore : rideRequests/{requestId}, offers/{driverId}, rides/{rideId}
    public static final String EXTRA_REQUEST_ID = "requestId";
    public static final String EXTRA_DRIVER_ID = "driverId";
    public static final String EXTRA_RIDE_ID = "rideId";

    // Coordonnées du trajet (RideRequestActivity -> VehicleChoiceActivity), en double
    public static final String EXTRA_DEPARTURE_LAT = "departureLat";
    public static final String EXTRA_DEPARTURE_LNG = "departureLng";
    public static final String EXTRA_DESTINATION_LAT = "destinationLat";
    public static final String EXTRA_DESTINATION_LNG = "destinationLng";

    // Demande d'un passager (DriverRequestsActivity -> CounterOfferActivity)
    public static final String EXTRA_ROUTE = "route";
    public static final String EXTRA_VEHICLE_TYPE = "vehicleType";
    public static final String EXTRA_OPTIONS = "options";
    public static final String EXTRA_PASSENGER_PRICE = "passengerPrice";   // float
    public static final String EXTRA_PASSENGER_RATING = "passengerRating"; // float

    // Offre envoyée (CounterOfferActivity -> DriverRequestsActivity)
    public static final String EXTRA_OFFER_PRICE = "offerPrice";           // float
}
