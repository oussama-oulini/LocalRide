/*
 * Projet : LocalRide
 * Fichier : NavigationFlowTest.java
 * Description : Vérification instrumentée des parcours passager et chauffeur
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.widget.RatingBar;

import androidx.test.espresso.ViewAssertion;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.ext.junit.rules.ActivityScenarioRule;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.swipeRight;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.anything;

@RunWith(AndroidJUnit4.class)
public class NavigationFlowTest {

    @Rule
    public ActivityScenarioRule<LoginActivity> activityRule =
            new ActivityScenarioRule<>(LoginActivity.class);

    @Test
    public void passengerCanRequestAcceptAndFinishRide() {
        login("passager@localride.ma");

        onView(withId(R.id.btnCommandRide)).perform(click());
        onView(withId(R.id.btnSearchVehicle)).perform(click());
        onView(withId(R.id.btnPublish)).perform(click());
        onData(anything()).inAdapterView(withId(R.id.lvDriverOffers))
                .atPosition(0).perform(click());
        onView(withId(R.id.btnAccept)).perform(click());
        onView(withText(R.string.negotiation_accept)).perform(click());
        onView(withId(R.id.btnEnd)).perform(click());
        onView(isAssignableFrom(RatingBar.class)).perform(swipeRight());
        onView(withText(R.string.confirm)).perform(click());
        onView(withText(R.string.history_title)).check(matches(isDisplayed()));
    }

    @Test
    public void driverCanSendAnOfferAndStartRide() {
        login("chauffeur@localride.ma");

        onData(anything()).inAdapterView(withId(R.id.lvRequests))
                .atPosition(0).perform(click());
        onView(withId(R.id.btnSendOffer)).perform(click());
        onView(withId(R.id.btnStart)).perform(click());
        onView(withId(R.id.btnCancel)).perform(click());
        onView(withText(R.string.tracking_cancel_confirm)).perform(click());
        onView(withId(R.id.lvRequests)).check(matches(isDisplayed()));
    }

    @Test
    public void passwordVisibilityCheckboxRevealsAndHidesLoginPassword() {
        onView(withId(R.id.etPassword)).perform(typeText("123456"), closeSoftKeyboard());
        onView(withId(R.id.cbShowPassword)).perform(click());
        onView(withId(R.id.etPassword)).check(hasPasswordVisibility(true));
        onView(withId(R.id.cbShowPassword)).perform(click());
        onView(withId(R.id.etPassword)).check(hasPasswordVisibility(false));
    }

    @Test
    public void registrationVisibilityCheckboxRevealsBothPasswords() {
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

    private void login(String email) {
        onView(withId(R.id.etEmail)).perform(replaceText(email), closeSoftKeyboard());
        onView(withId(R.id.etPassword)).perform(typeText("123456"), closeSoftKeyboard());
        onView(withId(R.id.btnLogin)).perform(click());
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
