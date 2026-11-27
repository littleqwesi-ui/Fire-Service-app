package com.fireservice.service;

import com.fireservice.data.UserRepository;
import com.fireservice.model.Role;
import com.fireservice.model.User;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Signing in and managing user accounts.
 * Passwords are salted and hashed with PBKDF2; five wrong passwords lock that account for 30 seconds.
 */
public class AuthService {
    /** Accounts created the very first time the program runs. Each must set a new password at first sign-in. */
    public static final String[][] DEFAULT_ACCOUNTS = {
            {"admin", "Admin@123", "System Administrator", "ADMIN"},
            {"dispatcher", "Dispatch@123", "Duty Dispatcher", "DISPATCHER"},
            {"officer", "Officer@123", "Station Officer", "FIREFIGHTER"},
    };

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,30}$");
    private static final int ITERATIONS = 120_000;
    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = 30_000;

    public enum Status { SUCCESS, INVALID, LOCKED, DISABLED }

    /** Result of a sign-in attempt. */
    public static final class LoginResult {
        public final Status status;
        public final User user;
        public final int attemptsLeft;
        public final long secondsLocked;

        LoginResult(Status status, User user, int attemptsLeft, long secondsLocked) {
            this.status = status;
            this.user = user;
            this.attemptsLeft = attemptsLeft;
            this.secondsLocked = secondsLocked;
        }
    }

    private final UserRepository users;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Integer> failures = new HashMap<>();
    private final Map<String, Long> lockedUntil = new HashMap<>();

    public AuthService(UserRepository users) throws IOException {
        this.users = users;
        if (users.isEmpty()) {
            for (String[] a : DEFAULT_ACCOUNTS) {
                users.put(new User(a[0], a[2], Role.valueOf(a[3]), hash(a[1].toCharArray()), true, true));
            }
            users.saveAll();
        }
    }

    // ------------------------------------------------------------------ login

    public synchronized LoginResult login(String username, char[] password) {
        String key = UserRepository.key(username);
        long now = System.currentTimeMillis();
        long until = lockedUntil.getOrDefault(key, 0L);
        if (now < until) return new LoginResult(Status.LOCKED, null, 0, (until - now + 999) / 1000);

        User user = users.find(key).orElse(null);
        boolean ok = user != null && verify(password, user.getPasswordHash());
        if (ok && !user.isActive()) return new LoginResult(Status.DISABLED, null, 0, 0);
        if (ok) {
            failures.remove(key);
            return new LoginResult(Status.SUCCESS, user, MAX_ATTEMPTS, 0);
        }
        int failed = failures.merge(key, 1, Integer::sum);
        if (failed >= MAX_ATTEMPTS) {
            failures.remove(key);
            lockedUntil.put(key, now + LOCK_MILLIS);
            return new LoginResult(Status.LOCKED, null, 0, LOCK_MILLIS / 1000);
        }
        return new LoginResult(Status.INVALID, null, MAX_ATTEMPTS - failed, 0);
    }

    // ----------------------------------------------------------- own account

    public synchronized void changePassword(User user, char[] current, char[] fresh) throws IOException {
        if (!verify(current, user.getPasswordHash())) throw new IllegalArgumentException("Your current password is incorrect.");
        setPassword(user, fresh);
    }

    /** Used straight after sign-in when the account must choose a new password. */
    public synchronized void setPassword(User user, char[] fresh) throws IOException {
        String problem = passwordProblem(fresh);
        if (problem != null) throw new IllegalArgumentException(problem);
        if (verify(fresh, user.getPasswordHash())) {
            throw new IllegalArgumentException("The new password must be different from the old one.");
        }
        user.setPasswordHash(hash(fresh));
        user.setMustChangePassword(false);
        users.saveAll();
    }

    /** Changing your own username needs your password, so nobody can do it from an unattended screen. */
    public synchronized void changeOwnUsername(User user, String newUsername, char[] password) throws IOException {
        if (!verify(password, user.getPasswordHash())) throw new IllegalArgumentException("Your password is incorrect.");
        rename(user, newUsername);
    }

    // ------------------------------------------------------------- admin only

    public synchronized User addUser(String username, String fullName, Role role, char[] tempPassword) throws IOException {
        checkUsername(username);
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("Please enter the person's full name.");
        String problem = passwordProblem(tempPassword);
        if (problem != null) throw new IllegalArgumentException(problem);
        User u = new User(username.trim(), fullName.trim(), role, hash(tempPassword), true, true);
        users.put(u);
        users.saveAll();
        return u;
    }

    public synchronized void updateUser(User user, String fullName, Role role, boolean active) throws IOException {
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("Please enter the person's full name.");
        boolean losesAdmin = user.getRole() == Role.ADMIN && user.isActive() && (role != Role.ADMIN || !active);
        if (losesAdmin && activeAdmins() <= 1) {
            throw new IllegalArgumentException("This is the last active administrator. Create another admin first.");
        }
        user.setFullName(fullName.trim());
        user.setRole(role);
        user.setActive(active);
        users.saveAll();
    }

    public synchronized void resetPassword(User user, char[] tempPassword) throws IOException {
        String problem = passwordProblem(tempPassword);
        if (problem != null) throw new IllegalArgumentException(problem);
        user.setPasswordHash(hash(tempPassword));
        user.setMustChangePassword(true);
        failures.remove(UserRepository.key(user.getUsername()));
        lockedUntil.remove(UserRepository.key(user.getUsername()));
        users.saveAll();
    }

    public synchronized void rename(User user, String newUsername) throws IOException {
        if (UserRepository.key(newUsername).equals(UserRepository.key(user.getUsername()))) {
            users.rename(user, newUsername); // only the capitalisation changed
        } else {
            checkUsername(newUsername);
            users.rename(user, newUsername);
        }
        users.saveAll();
    }

    public synchronized java.util.List<User> allUsers() {
        return users.findAll();
    }

    // ---------------------------------------------------------------- helpers

    private int activeAdmins() {
        int n = 0;
        for (User u : users.findAll()) if (u.getRole() == Role.ADMIN && u.isActive()) n++;
        return n;
    }

    private void checkUsername(String username) {
        if (username == null || !USERNAME.matcher(username.trim()).matches()) {
            throw new IllegalArgumentException("Usernames must be 3-30 characters: letters, numbers, dot, dash or underscore.");
        }
        if (users.find(username).isPresent()) throw new IllegalArgumentException("The username \"" + username.trim() + "\" is already taken.");
    }

    /** null if acceptable, otherwise a message explaining what is wrong. */
    public static String passwordProblem(char[] pw) {
        if (pw == null || pw.length < 8) return "Passwords must be at least 8 characters long.";
        boolean letter = false, digit = false;
        for (char c : pw) {
            if (Character.isLetter(c)) letter = true;
            if (Character.isDigit(c)) digit = true;
        }
        if (!letter || !digit) return "Passwords must contain both letters and numbers.";
        return null;
    }

    private String hash(char[] password) {
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        Base64.Encoder b64 = Base64.getEncoder();
        return ITERATIONS + ":" + b64.encodeToString(salt) + ":" + b64.encodeToString(pbkdf2(password, salt, ITERATIONS));
    }

    private static boolean verify(char[] password, String stored) {
        try {
            String[] p = stored.split(":");
            if (p.length != 3) return false;
            byte[] salt = Base64.getDecoder().decode(p[1]);
            byte[] expected = Base64.getDecoder().decode(p[2]);
            return MessageDigest.isEqual(expected, pbkdf2(password, salt, Integer.parseInt(p[0])));
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available on this Java installation", e);
        } finally {
            spec.clearPassword();
        }
    }
}
