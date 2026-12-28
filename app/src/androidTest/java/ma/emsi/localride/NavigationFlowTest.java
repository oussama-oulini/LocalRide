/*
 * Projet : LocalRide
 * Fichier : NavigationFlowTest.java
 * Description : Vérification instrumentée des parcours passager et chauffeur (courses fictives, sans écriture dans Firestore)
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.RatingBar;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.ViewAssertion;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.firebase.auth.FirebaseAuth;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.action.ViewActions.swipeRight;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertNull;

/**
 * Sans requestId ni rideId, les écrans affichent une course fictive : les tests n'ont besoin
 * ni d'un compte Firebase ni d'Internet, et ne modifient pas la base de l'équipe.
 */
@RunWith(AndroidJUnit4.class)
public class NavigationFlowTest {

    private final Context context = ApplicationProvider.getApplicationContext();
    private ActivityScenario<? extends Activity> scenario;

    /** Une session ouverte sur l'appareil ferait lire (et modifier) de vraies données. */
    @Before
    public void signOut() {
        FirebaseAuth.getInstance().signOut();
    }

    @After
    public void closeScreen() {
        if (scenario != null) scenario.close();
    }

    @Test
    public void passengerCanAcceptAnOfferAndFinishRide() {
        Intent intent = new Intent(context, NegotiationActivity.class);
        new Ride("Guéliz", "Jemaa el-Fna", 4.1f, 1, "27/12/2026", "18:30", "Confort", null, 40f).putExtras(intent);
        intent.putExtra(NegotiationActivity.EXTRA_DRIVER_NAME, "Yassine");
        intent.putExtra(NegotiationActivity.EXTRA_FINAL_PRICE, 45f);
        intent.putExtra(Constants.EXTRA_ROLE, Constants.ROLE_PASSAGER);
        scenario = ActivityScenario.launch(intent);

        onView(withId(R.id.btnAccept)).perform(click());
        onView(withText(R.string.negotiation_accept)).inRoot(isDialog()).perform(click());
        onView(withId(R.id.tvDestinationPin)).check(matches(withText("Jemaa el-Fna")));
        onView(withId(R.id.rideMap)).check(matches(isDisplayed()));
        onView(withId(R.id.tvMapHint)).check(matches(withText(R.string.map_hint_simulated)));
        onView(withId(R.id.btnVerifyVehicle)).check(matches(not(isDisplayed()))); // rien à vérifier
        onView(withId(R.id.btnNearby)).check(matches(not(isDisplayed())));        // réservé au chauffeur
        onView(withId(R.id.btnEnd)).perform(scrollTo(), click());
        onView(isAssignableFrom(RatingBar.class)).perform(swipeRight());
        onView(withText(R.string.confirm)).perform(click());
        onView(withText(R.string.history_title)).check(matches(isDisplayed()));
    }

    @Test
    public void driverCanWarnPassengerAndCancelRide() {
        Intent intent = new Intent(context, LiveTrackingActivity.class);
        intent.putExtra(Constants.EXTRA_ROLE, Constants.ROLE_CHAUFFEUR);
        scenario = ActivityScenario.launch(intent);

        onView(withId(R.id.btnNearby)).perform(scrollTo(), click());
        onView(withId(R.id.btnNearby)).check(matches(not(isEnabled())));
        onView(withId(R.id.btnCancel)).perform(scrollTo(), click());
        onView(withText(R.string.tracking_cancel_confirm)).perform(click());
        onView(withText(R.string.requests_title)).check(matches(isDisplayed()));
    }

    @Test
    public void driverWithoutSessionSeesNoRequest() {
        scenario = ActivityScenario.launch(DriverRequestsActivity.class);

        onView(withId(R.id.tvEmpty)).check(matches(withText(R.string.requests_error)));
        onView(withId(R.id.cardAccepted)).check(matches(not(isDisplayed())));
    }

    @Test
    public void driverLogoutReturnsToLogin() {
        scenario = ActivityScenario.launch(DriverRequestsActivity.class);

        openActionBarOverflowOrOptionsMenu(context);
        onView(withText(R.string.menu_logout)).perform(click());
        onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click());
        onView(withId(R.id.btnLogin)).check(matches(isDisplayed()));
        assertNull(FirebaseAuth.getInstance().getCurrentUser());
    }

    @Test
    public void passwordVisibilityCheckboxRevealsAndHidesLoginPassword() {
        scenario = ActivityScenario.launch(LoginActivity.class);
        onView(withId(R.id.etPassword)).perform(typeText("123456"), closeSoftKeyboard());
        onView(withId(R.id.cbShowPassword)).perform(click());
        onView(withId(R.id.etPassword)).check(hasPasswordVisibility(true));
        onView(withId(R.id.cbShowPassword)).perform(click());
        onView(withId(R.id.etPassword)).check(hasPasswordVisibility(false));
    }

    @Test
    public void registrationVisibilityCheckboxRevealsBothPasswords() {
        scenario = ActivityScenario.launch(LoginActivity.class);
        onView(withId(R.id.btnGoRegister)).perform(click());
        onView(withId(R.id.etPassword)).perform(typeText("password123"), closeSoftKeyboard());
        onView(withId(R.id.etConfirmPassword)).perform(typeText("password123"), closeSoftKeyboard());
        onView(withId(R.id.cbShowPasswords)).perform(click());
        onView(withId(R.id.etPassword)).check(hasPasswordVisibility(true));
        onView(withId(R.id.etConfirmPassword)).check(hasPasswordVisibility(true));
        onView(withId(R.id.cbShowPasswords)).perform(click());
        onView(withId(R.id.etPassword)).check(hasPasswordVisibility(false));
        onView(withId(R.id.etConfirmPassword)).check(hasPasswordVisibility(false));
    }

    private ViewAssertion hasPasswordVisibility(boolean visible) {
        return (view, noViewFoundException) -> {
            if (noViewFoundException != null) throw noViewFoundException;
            android.widget.EditText field = (android.widget.EditText) view;
            boolean isVisible = field.getTransformationMethod()
                    instanceof android.text.method.HideReturnsTransformationMethod;
            org.junit.Assert.assertEquals(visible, isVisible);
        };
    }
}
