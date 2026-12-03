/*
 * Projet : LocalRide
 * Fichier : MockAccountStore.java
 * Description : Stockage en mémoire des comptes de démonstration et des inscriptions
 * Responsable(s) :
 * - Safouane NAIM
 * - Nouamane KHARAS
 */
package ma.emsi.localride;

import java.util.ArrayList;
import java.util.List;

public final class MockAccountStore {
    private static final List<Account> ACCOUNTS = new ArrayList<>();

    static {
        ACCOUNTS.add(new Account("passager@localride.ma", "123456", "Yassine Alaoui", Constants.ROLE_PASSAGER));
        ACCOUNTS.add(new Account("chauffeur@localride.ma", "123456", "Karim Benali", Constants.ROLE_CHAUFFEUR));
    }

    private MockAccountStore() { }

    public static synchronized Account authenticate(String email, String password) {
        for (Account account : ACCOUNTS) {
            if (account.email.equalsIgnoreCase(email) && account.password.equals(password)) return account;
        }
        return null;
    }

    public static synchronized boolean register(String email, String password, String username, String role) {
        for (Account account : ACCOUNTS) {
            if (account.email.equalsIgnoreCase(email)) return false;
        }
        ACCOUNTS.add(new Account(email, password, username, role));
        return true;
    }

    public static final class Account {
        public final String email;
        public final String password;
        public final String username;
        public final String role;

        private Account(String email, String password, String username, String role) {
            this.email = email;
            this.password = password;
            this.username = username;
            this.role = role;
        }
    }
}
