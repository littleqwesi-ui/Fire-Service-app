package com.fireservice;

import com.fireservice.data.IncidentRepository;
import com.fireservice.data.UnitRepository;
import com.fireservice.data.UserRepository;
import com.fireservice.service.AuthService;
import com.fireservice.service.IncidentService;
import com.fireservice.service.SampleData;
import com.fireservice.ui.AppFrame;
import com.fireservice.ui.SplashScreen;
import com.fireservice.ui.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Fire Service Incident Reporting System.
 * Run this class. All data is stored in the "data" folder of the folder the program starts in.
 */
public class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            try {
                // The cross-platform look respects our colours on Windows, macOS and Linux alike.
                MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme());
                UIManager.setLookAndFeel(new MetalLookAndFeel());
            } catch (Exception ignored) {
                // fall back to Swing's default
            }
            Theme.installDefaults();

            SplashScreen splash = new SplashScreen();
            splash.open();

            // Load the data a moment after the splash has appeared, so it is on screen first.
            javax.swing.Timer load = new javax.swing.Timer(350, e -> {
                try {
                    Path data = Path.of("data");
                    boolean firstRun = !Files.exists(data.resolve("incidents.db"));

                    IncidentRepository incidentRepo = new IncidentRepository(data.resolve("incidents.db"));
                    UnitRepository unitRepo = new UnitRepository(data.resolve("units.db"));
                    UserRepository userRepo = new UserRepository(data.resolve("users.db"));

                    IncidentService incidents = new IncidentService(incidentRepo, unitRepo);
                    AuthService auth = new AuthService(userRepo);
                    if (firstRun) SampleData.load(incidents);

                    AppFrame frame = new AppFrame(incidents, auth);
                    splash.finish(() -> frame.setVisible(true));
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(null,
                            "The Fire Service system could not start:\n" + ex.getMessage()
                                    + "\n\nCheck that the program is allowed to create a 'data' folder here.",
                            "Fire Service IRS", JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                }
            });
            load.setRepeats(false);
            load.start();
        });
    }
}
