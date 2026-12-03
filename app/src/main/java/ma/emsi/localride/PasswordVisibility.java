/*
 * Projet : LocalRide
 * Fichier : PasswordVisibility.java
 * Description : Affichage et masquage des mots de passe dans les formulaires
 * Responsable(s) :
 * - Safouane NAIM
 * - Nouamane KHARAS
 */
package ma.emsi.localride;

import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.widget.EditText;

final class PasswordVisibility {

    private PasswordVisibility() { }

    static void setVisible(EditText field, boolean visible) {
        int cursor = field.getSelectionStart();
        field.setTransformationMethod(visible
                ? HideReturnsTransformationMethod.getInstance()
                : PasswordTransformationMethod.getInstance());
        if (cursor >= 0) field.setSelection(Math.min(cursor, field.length()));
    }
}
