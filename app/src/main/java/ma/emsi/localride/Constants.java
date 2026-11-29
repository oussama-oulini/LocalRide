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

    // Demande d'un passager (DriverRequestsActivity -> CounterOfferActivity)
    public static final String EXTRA_ROUTE = "route";
    public static final String EXTRA_VEHICLE_TYPE = "vehicleType";
    public static final String EXTRA_OPTIONS = "options";
    public static final String EXTRA_PASSENGER_PRICE = "passengerPrice";   // float
    public static final String EXTRA_PASSENGER_RATING = "passengerRating"; // float

    // Offre envoyée (CounterOfferActivity -> DriverRequestsActivity)
    public static final String EXTRA_OFFER_PRICE = "offerPrice";           // float
}
