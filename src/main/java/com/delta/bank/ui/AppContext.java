package com.delta.bank.ui;

import com.delta.bank.model.User;
import com.delta.bank.service.AuthService;
import com.delta.bank.service.BankService;

/** The services and session state every screen needs, handed down from {@link MainWindow}. */
public final class AppContext {

    /** Screen identifiers, used as {@code CardLayout} keys. */
    public static final String DASHBOARD = "dashboard";
    public static final String ACCOUNTS = "accounts";
    public static final String OPEN_ACCOUNT = "open-account";
    public static final String TRANSACT = "transact";
    public static final String HISTORY = "history";
    public static final String INTEREST = "interest";

    private final BankService bank;
    private final AuthService auth;
    private Navigator navigator;
    private User user;

    public AppContext(BankService bank, AuthService auth) {
        this.bank = bank;
        this.auth = auth;
    }

    public BankService bank() {
        return bank;
    }

    public AuthService auth() {
        return auth;
    }

    public Navigator nav() {
        return navigator;
    }

    void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    public User user() {
        return user;
    }

    void setUser(User user) {
        this.user = user;
    }

    /** How screens move around the application. */
    public interface Navigator {

        void go(String screenId);

        /** Opens the transact screen with an account already filled in. */
        void transactFor(long accountNumber);

        /** Opens the history screen filtered to one account. */
        void historyFor(long accountNumber);

        void signOut();
    }
}
